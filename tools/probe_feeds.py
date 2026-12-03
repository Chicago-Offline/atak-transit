#!/usr/bin/env python3
"""Probe every candidate feed and emit the shipping registry.

A registry row only earns "open" by answering, right now, with a body that
decodes as GTFS-Realtime and carries entities. Everything else is recorded with
the reason it failed, because a bad URL and a missing feed are different facts
and the difference matters when someone later asks "does Houston have data?".

Vehicle positions get a geography check: the first vehicle's lat/lon is compared
against the agency bounding box from the static feed. A feed that answers 200
with vehicles in the wrong state is a copy-paste error, not coverage.
"""

import argparse
import concurrent.futures
import datetime
import json
import os
import pathlib
import sys
import urllib.error
import urllib.request

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import gtfsrt_scan  # noqa: E402

ROOT = pathlib.Path(__file__).resolve().parents[1]
CANDIDATES = ROOT / "build" / "candidates.json"
REGISTRY = ROOT / "registry" / "agencies.json"
REPORT = ROOT / "docs" / "PROBE-REPORT.md"

UA = "atak-transit-registry/0.1 (+https://github.com/Chicago-Offline/atak-transit)"
TIMEOUT = 15
WORKERS = 12
MAX_BYTES = 4 * 1024 * 1024
PAD = 0.75  # degrees of slack around a bbox; agencies run past their own box


PROXY_BODY_LIMIT = 512  # a 5xx this small is an intermediary's error page


def _get(url):
    req = urllib.request.Request(url, headers={"User-Agent": UA, "Accept": "*/*"})
    try:
        with urllib.request.urlopen(req, timeout=TIMEOUT) as r:
            return r.status, r.read(MAX_BYTES), r.headers.get("Content-Type", "")
    except urllib.error.HTTPError as e:
        body = b""
        try:
            body = e.read(PROXY_BODY_LIMIT)
        except Exception:  # noqa: BLE001
            pass
        return e.code, body, (e.headers.get("Content-Type", "") if e.headers else "")
    except Exception as e:  # noqa: BLE001 - every failure mode is a datapoint
        return None, b"", f"error:{type(e).__name__}:{e}"[:160]


def unreachable_here(status, body):
    """Distinguish 'the network between us and the agency failed' from 'the
    agency failed'.

    This host egresses through a local proxy. Plain http:// requests come back
    502 with a ~55 byte proxy error page, and CONNECT failures surface as
    'Tunnel connection failed'. Recording those as dead feeds would have
    condemned roughly twenty working agencies — York Region answers 502 on
    http and 200 with 6.5 KB on https from this very machine.
    """
    if status is None:
        return True
    # 52x is Cloudflare telling us the agency's own origin is unreachable --
    # still not a statement about whether the feed URL is correct.
    if 520 <= status <= 527:
        return True
    return status in (502, 503, 504) and len(body) < PROXY_BODY_LIMIT


def fetch(url):
    """Fetch, upgrading http:// to https:// first.

    Much of the MobilityData catalog still lists http:// endpoints that have
    since been TLS-only. Try the secure scheme, fall back to what the catalog
    said, and report which one worked so the registry can be corrected.
    """
    attempts = [url]
    if url.startswith("http://"):
        attempts.insert(0, "https://" + url[len("http://"):])

    last = (None, b"", "no attempt")
    for candidate in attempts:
        status, body, ctype = _get(candidate)
        last = (status, body, ctype)
        if status == 200 and body:
            return status, body, ctype, candidate
        if status is not None and not unreachable_here(status, body):
            return status, body, ctype, candidate
    return (*last, attempts[-1])


# --- non-GTFS-RT protocol adapters -------------------------------------------
#
# Three families predate or ignore GTFS-Realtime and together cover Chicago,
# Pittsburgh, NYC buses and the OneBusAway deployments. Each needs a key, so
# these only actually probe when one is present in the environment as
# ATAK_TRANSIT_KEY_<ID> with the id upper-cased and non-alphanumerics as "_"
# (e.g. ATAK_TRANSIT_KEY_US_IL_CTA_BUS). Without a key the verdict stays
# needs_key, but the row records exactly which variable would unlock it.


def key_env_name(agency_id):
    return "ATAK_TRANSIT_KEY_" + "".join(
        c.upper() if c.isalnum() else "_" for c in agency_id
    )


def _json_get(url):
    status, body, ctype, used = fetch(url)
    if status != 200 or not body:
        return None, {"status": status, "bytes": len(body),
                      "reason": "unreachable_from_this_host"
                      if unreachable_here(status, body) else "http_error"}
    try:
        return json.loads(body.decode("utf-8", "replace")), {"status": status,
                                                             "bytes": len(body)}
    except ValueError:
        return None, {"status": status, "bytes": len(body), "reason": "not_json"}


def probe_bustime(agency, key):
    """Clever Devices BusTime / TrueTime. CTA bus and Pittsburgh PRT.

    Needs an rt= or vid= argument on every call — there is no "give me
    everything" query, which is the quota problem noted in the registry.
    """
    url = agency["feeds"]["vehicle_positions"]
    sep = "&" if "?" in url else "?"
    probe_route = agency.get("probe_route", "22")
    doc, meta = _json_get(f"{url}{sep}key={key}&format=json&rt={probe_route}")
    if doc is None:
        return meta
    resp = doc.get("bustime-response", {})
    if "error" in resp and not resp.get("vehicle"):
        meta.update({"ok": False, "reason": "api_error",
                     "detail": str(resp["error"])[:120]})
        return meta
    vehicles = resp.get("vehicle", [])
    meta.update({"ok": bool(vehicles), "vehicle_positions": len(vehicles)})
    if vehicles:
        v = vehicles[0]
        try:
            meta["first_vehicle"] = {"lat": round(float(v["lat"]), 5),
                                     "lon": round(float(v["lon"]), 5)}
        except (KeyError, TypeError, ValueError):
            pass
    return meta


def probe_ttpositions(agency, key):
    """CTA Train Tracker. XML, and a different key from the bus API."""
    url = agency["feeds"]["vehicle_positions"]
    sep = "&" if "?" in url else "?"
    routes = "red,blue,brn,g,org,p,pink,y"
    status, body, ctype, used = fetch(f"{url}{sep}key={key}&rt={routes}&outputType=JSON")
    meta = {"status": status, "bytes": len(body)}
    if status != 200 or not body:
        meta["reason"] = ("unreachable_from_this_host"
                          if unreachable_here(status, body) else "http_error")
        return meta
    text = body.decode("utf-8", "replace")
    try:
        doc = json.loads(text)
    except ValueError:
        meta.update({"ok": False, "reason": "xml_fallback_not_parsed"})
        return meta
    routes_out = doc.get("ctatt", {}).get("route", [])
    trains = []
    for r in routes_out if isinstance(routes_out, list) else [routes_out]:
        t = r.get("train", [])
        trains.extend(t if isinstance(t, list) else [t])
    meta.update({"ok": bool(trains), "vehicle_positions": len(trains)})
    if trains:
        try:
            meta["first_vehicle"] = {"lat": round(float(trains[0]["lat"]), 5),
                                     "lon": round(float(trains[0]["lon"]), 5)}
        except (KeyError, TypeError, ValueError):
            pass
    return meta


def probe_siri(agency, key):
    """SIRI VehicleMonitoring. MTA Bus Time."""
    url = agency["feeds"]["vehicle_positions"]
    sep = "&" if "?" in url else "?"
    doc, meta = _json_get(f"{url}{sep}key={key}&VehicleMonitoringDetailLevel=basic")
    if doc is None:
        return meta
    try:
        deliveries = doc["Siri"]["ServiceDelivery"]["VehicleMonitoringDelivery"]
        activity = deliveries[0].get("VehicleActivity", [])
    except (KeyError, IndexError, TypeError):
        meta.update({"ok": False, "reason": "unexpected_siri_shape"})
        return meta
    meta.update({"ok": bool(activity), "vehicle_positions": len(activity)})
    if activity:
        try:
            loc = activity[0]["MonitoredVehicleJourney"]["VehicleLocation"]
            meta["first_vehicle"] = {"lat": round(float(loc["Latitude"]), 5),
                                     "lon": round(float(loc["Longitude"]), 5)}
        except (KeyError, TypeError, ValueError):
            pass
    return meta


def probe_onebusaway(agency, key):
    """OneBusAway REST. One API fronts many operators; 'TEST' is public."""
    root = agency["feeds"]["api_root"].rstrip("/")
    doc, meta = _json_get(f"{root}/agencies-with-coverage.json?key={key}")
    if doc is None:
        return meta
    try:
        entries = doc["data"]["list"]
    except (KeyError, TypeError):
        meta.update({"ok": False, "reason": "unexpected_oba_shape"})
        return meta
    meta.update({"ok": bool(entries), "covered_agencies": len(entries),
                 "note": "agency coverage listing; vehicle counts need per-route calls"})
    return meta


ADAPTERS = {
    "bustime": probe_bustime,
    "ttpositions": probe_ttpositions,
    "siri": probe_siri,
    "onebusaway": probe_onebusaway,
}


def in_bbox(pt, box):
    if not pt or not box:
        return None
    minlon, minlat, maxlon, maxlat = box
    return (minlon - PAD <= pt["lon"] <= maxlon + PAD
            and minlat - PAD <= pt["lat"] <= maxlat + PAD)


def probe_agency(agency):
    result = {
        "checked_at": datetime.datetime.now(datetime.timezone.utc)
                      .replace(microsecond=0).isoformat(),
        "verdict": "unknown",
        "feeds": {},
    }

    if agency["protocol"] != "gtfs-rt":
        adapter = ADAPTERS.get(agency["protocol"])
        env_name = key_env_name(agency["id"])
        result["key_env"] = env_name
        key = os.environ.get(env_name) or agency["auth"].get("public_test_key")
        if adapter is None:
            result["verdict"] = "unprobed"
            result["detail"] = f"no adapter for protocol {agency['protocol']}"
            return result
        if not key:
            result["verdict"] = "needs_key"
            result["detail"] = f"set {env_name} to probe this feed"
            return result
        meta = adapter(agency, key)
        meta["key_source"] = ("env" if os.environ.get(env_name)
                              else "public_test_key")
        result["feeds"]["vehicle_positions"] = meta
        if meta.get("ok"):
            pt = meta.get("first_vehicle")
            if pt and in_bbox(pt, agency.get("bbox")) is False:
                result["verdict"] = "suspect"
            else:
                result["verdict"] = "open"
        elif meta.get("reason") == "unreachable_from_this_host":
            result["verdict"] = "unreachable"
        elif meta.get("reason") == "api_error":
            result["verdict"] = "needs_key"
        else:
            result["verdict"] = "dead"
        return result

    if agency["auth"]["mode"] != "none":
        result["verdict"] = "needs_key"
        result["detail"] = "credentialed feed; not probed without a key"
        return result

    best = "dead"
    for kind, url in sorted(agency["feeds"].items()):
        status, body, ctype, used = fetch(url)
        f = {"status": status, "bytes": len(body)}
        if used != url:
            f["url_used"] = used
            f["scheme_upgraded"] = True
        if status != 200 or not body:
            f["ok"] = False
            if unreachable_here(status, body):
                f["reason"] = "unreachable_from_this_host"
                if best == "dead":
                    best = "unreachable"
            else:
                f["reason"] = "http_error" if status else ctype
            if status in (401, 403):
                best = "needs_key" if best in ("dead", "unreachable") else best
        elif not gtfsrt_scan.looks_like_gtfs_rt(body):
            f["ok"] = False
            f["reason"] = "not_gtfs_rt"
            f["content_type"] = ctype[:60]
        else:
            try:
                scan = gtfsrt_scan.scan(body)
            except gtfsrt_scan.WireError as e:
                f["ok"] = False
                f["reason"] = f"decode_failed:{e}"
            else:
                f["ok"] = scan["entities"] > 0
                f.update({k: scan[k] for k in
                          ("entities", "vehicle_positions", "trip_updates", "alerts")})
                if scan["first_vehicle"]:
                    f["first_vehicle"] = scan["first_vehicle"]
                    inside = in_bbox(scan["first_vehicle"], agency.get("bbox"))
                    if inside is not None:
                        f["in_bbox"] = inside
                if not f["ok"]:
                    f["reason"] = "empty_feed"
                    if best in ("dead", "unreachable"):
                        best = "empty"
                elif f.get("in_bbox") is False:
                    f["reason"] = "vehicle_outside_agency_bbox"
                    best = "suspect"
                elif best not in ("open", "suspect"):
                    best = "open"
                elif best == "dead":
                    best = "open"
        result["feeds"][kind] = f

    if any(f.get("ok") for f in result["feeds"].values()) and best != "suspect":
        best = "open"
    result["verdict"] = best
    return result


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--limit", type=int, default=0, help="probe only the first N agencies")
    ap.add_argument("--metro", help="probe a single metro id")
    args = ap.parse_args()

    agencies = json.loads(CANDIDATES.read_text())
    if args.metro:
        agencies = [a for a in agencies if a["metro"] == args.metro]
    if args.limit:
        agencies = agencies[:args.limit]

    with concurrent.futures.ThreadPoolExecutor(max_workers=WORKERS) as pool:
        for agency, probe in zip(agencies, pool.map(probe_agency, agencies)):
            agency["probe"] = probe

    tally = {}
    for a in agencies:
        tally[a["probe"]["verdict"]] = tally.get(a["probe"]["verdict"], 0) + 1

    registry = {
        "schema": "chioff.transit.registry.v1",
        "generated_at": datetime.datetime.now(datetime.timezone.utc)
                        .replace(microsecond=0).isoformat(),
        "generator": "tools/probe_feeds.py",
        "note": "Regenerate with tools/fetch_catalog.py && tools/build_candidates.py && tools/probe_feeds.py. Verdicts are observations with a timestamp, not guarantees.",
        "tally": tally,
        "agencies": agencies,
    }
    REGISTRY.parent.mkdir(parents=True, exist_ok=True)
    REGISTRY.write_text(json.dumps(registry, indent=2, ensure_ascii=False) + "\n")
    write_report(registry)

    print(f"probed {len(agencies)} agencies")
    for verdict in sorted(tally, key=lambda v: -tally[v]):
        print(f"  {verdict:<10} {tally[verdict]}")
    print(f"wrote {REGISTRY} and {REPORT}")
    return 0


def md(cell):
    """Escape a value for a markdown table cell. Agency names contain pipes —
    e.g. "BC Transit (Central Fraser Valley| Chilliwack| Agassiz-Harrison)"."""
    return str(cell).replace("|", "\\|")


def write_report(registry):
    rows_open, rows_key, rows_bad = [], [], []
    for a in registry["agencies"]:
        p = a["probe"]
        vp = p["feeds"].get("vehicle_positions", {})
        if p["verdict"] == "open":
            n = vp.get("vehicle_positions") or vp.get("entities") or ""
            loc = vp.get("first_vehicle")
            loc = f"{loc['lat']}, {loc['lon']}" if loc else "—"
            rows_open.append(f"| {md(a['city'])} | {md(a['name'])} | {n} | {loc} | {md(', '.join(sorted(a['feeds'])))} |")
        elif p["verdict"] == "needs_key":
            signup = (a["auth"].get("signup") or "")[:70]
            rows_key.append(f"| {md(a['city'])} | {md(a['name'])} | {a['protocol']} | {a['auth']['mode']} | {signup} |")
        else:
            reasons = "; ".join(f"{k}:{v.get('reason') or v.get('status')}" for k, v in p["feeds"].items()) or p.get("detail", "")
            rows_bad.append(f"| {md(a['city'])} | {md(a['name'])} | {p['verdict']} | {md(reasons[:90])} |")

    REPORT.parent.mkdir(parents=True, exist_ok=True)
    REPORT.write_text(rf"""# Feed probe report

Generated {registry['generated_at']} by \`tools/probe_feeds.py\`.
This file is **output**, not documentation — do not hand-edit it.

A verdict is an observation at a moment in time from one host on one network.
\`open\` means the feed answered 200 with a body that decoded as GTFS-Realtime and
contained at least one entity. \`dead\` means our URL failed, which is not proof the
agency lacks a feed.

Tally: {json.dumps(registry['tally'])}

## Open — no credential ({len(rows_open)})

| City | Agency | Vehicles | First vehicle | Feeds |
|---|---|---|---|---|
{chr(10).join(sorted(rows_open)) or '| — | | | | |'}

## Credentialed ({len(rows_key)})

| City | Agency | Protocol | Auth | Signup |
|---|---|---|---|---|
{chr(10).join(sorted(rows_key)) or '| — | | | | |'}

## Failed or suspect ({len(rows_bad)})

| City | Agency | Verdict | Detail |
|---|---|---|---|
{chr(10).join(sorted(rows_bad)) or '| — | | | |'}
""")


if __name__ == "__main__":
    sys.exit(main())
