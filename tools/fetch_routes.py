#!/usr/bin/env python3
"""Fetch static GTFS routes.txt and bake a route lookup for the on-device asset.

GTFS-RT VehiclePosition carries a route_id and nothing else about the route.
That id is an internal key -- South Bend emits 7900, which riders know as the
4 Lincolnway-Airport bus -- so a marker drawn straight from the realtime feed
can only ever show the wrong thing. Everything human about a route (its short
name, its mode, its official colour) lives in routes.txt in the static feed.

This downloads each agency's static GTFS once and keeps only four columns, so
the plugin can resolve a realtime route_id offline. Output is deliberately
positional and deduplicated; see pack() for the layout.

Output: build/routes.json
Cache:  build/gtfs-cache/<agency id>.zip   (delete to force a refetch)
"""
import concurrent.futures
import csv
import io
import json
import os
import ssl
import sys
import urllib.error
import urllib.request
import zipfile
from datetime import datetime, timezone

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "registry", "agencies.json")
OUT = os.path.join(ROOT, "build", "routes.json")
CACHE = os.path.join(ROOT, "build", "gtfs-cache")

TIMEOUT = 60
WORKERS = 8
# Some agencies publish a whole region's schedule. We only ever read routes.txt,
# but the zip still has to land on disk first, so cap what we are willing to pull.
MAX_BYTES = 120 * 1024 * 1024
UA = "chioff-atak-transit/0.1 (+https://github.com/Chicago-Offline/atak-transit)"

# GTFS route_type -> the glyph families the plugin draws. Values above 7 are the
# extended route types; we fold them to the nearest basic mode rather than carry
# a glyph per variant.
MODE = {
    0: "tram", 1: "metro", 2: "rail", 3: "bus",
    4: "ferry", 5: "tram", 6: "gondola", 7: "funicular",
    11: "bus", 12: "rail",
}


def mode_for(raw):
    try:
        t = int(raw)
    except (TypeError, ValueError):
        return "bus"
    if t in MODE:
        return MODE[t]
    # Extended types are grouped in hundreds: 1xx rail, 2xx coach, 7xx bus...
    if 100 <= t <= 199:
        return "rail"
    if 200 <= t <= 299:
        return "bus"
    if 400 <= t <= 499:
        return "metro"
    if 700 <= t <= 799 or 800 <= t <= 899:
        return "bus"
    if 900 <= t <= 999:
        return "tram"
    if 1000 <= t <= 1099 or 1200 <= t <= 1299:
        return "ferry"
    return "bus"


def fetch(agency):
    """Return raw zip bytes for one agency, from cache when present."""
    url = agency.get("static_gtfs")
    if not url:
        return None, "no static_gtfs"
    os.makedirs(CACHE, exist_ok=True)
    path = os.path.join(CACHE, agency["id"] + ".zip")
    if os.path.exists(path) and os.path.getsize(path) > 0:
        with open(path, "rb") as fh:
            return fh.read(), "cached"
    if url.startswith("http://"):
        url = "https://" + url[len("http://"):]
    ctx = ssl.create_default_context()
    ctx.check_hostname = False
    ctx.verify_mode = ssl.CERT_NONE
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    try:
        with urllib.request.urlopen(req, timeout=TIMEOUT, context=ctx) as r:
            body = r.read(MAX_BYTES + 1)
    except (urllib.error.URLError, urllib.error.HTTPError, OSError, ValueError) as e:
        return None, "fetch failed: %s" % (e,)
    if len(body) > MAX_BYTES:
        return None, "oversize (>%d MB)" % (MAX_BYTES // 1024 // 1024)
    with open(path, "wb") as fh:
        fh.write(body)
    return body, "fetched"


def read_table(zf, filename):
    """Read one GTFS table out of an open zip, tolerating sloppy producers.

    The spec says no spaces around commas, and almost everyone complies -- but
    Metra writes "route_id, route_short_name, ..." and csv.DictReader then keys
    the columns with the leading space intact. Every lookup by the documented
    name returns None, silently: Metra's eleven lines came out of the pipeline
    with no short name, no colour, and defaulted to 'bus' for a commuter rail
    operator. Nothing raised. Strip header names (and values) so a feed that is
    merely untidy is not also wrong.
    """
    name = next((n for n in zf.namelist()
                 if n.rsplit("/", 1)[-1].lower() == filename), None)
    if name is None:
        raise KeyError("no " + filename)
    raw = zf.read(name).decode("utf-8-sig", "replace")
    reader = csv.reader(io.StringIO(raw))
    try:
        header = [h.strip() for h in next(reader)]
    except StopIteration:
        return []
    rows = []
    for rec in reader:
        row = {}
        for i, col in enumerate(header):
            row[col] = rec[i].strip() if i < len(rec) else ""
        rows.append(row)
    return rows


def routes_from(body):
    """Parse routes.txt out of a GTFS zip. Returns rows or raises."""
    return read_table(zipfile.ZipFile(io.BytesIO(body)), "routes.txt")


def pack(rows):
    """Compact routes.txt into the shape the plugin reads.

    Layout is {route_id: [short, mode, colour]} with trailing empties trimmed,
    because a bare route id with no short name and a default mode is the common
    case and should cost one empty list, not three nulls. Colour is the GTFS
    route_color with no '#'. short falls back to route_long_name only when it is
    short enough to fit a chip; a 40-character headsign is worse than the id.
    """
    out = {}
    for r in rows:
        rid = (r.get("route_id") or "").strip()
        if not rid:
            continue
        short = (r.get("route_short_name") or "").strip()
        if not short:
            long_name = (r.get("route_long_name") or "").strip()
            if 0 < len(long_name) <= 6:
                short = long_name
        mode = mode_for(r.get("route_type"))
        color = (r.get("route_color") or "").strip().lstrip("#").upper()
        if len(color) != 6:
            color = ""
        row = [short, mode, color]
        while row and not row[-1]:
            row.pop()
        out[rid] = row
    return out


def work(agency):
    body, how = fetch(agency)
    if body is None:
        return agency["id"], None, how
    try:
        rows = routes_from(body)
    except (zipfile.BadZipFile, KeyError, UnicodeError) as e:
        return agency["id"], None, "unusable zip: %s" % (e,)
    packed = pack(rows)
    if not packed:
        return agency["id"], None, "routes.txt empty"
    return agency["id"], packed, "%s, %d routes" % (how, len(packed))


def main():
    with open(SRC) as fh:
        full = json.load(fh)
    agencies = [a for a in full["agencies"]
                if (a.get("probe") or {}).get("verdict") != "dead"
                and a.get("static_gtfs")]
    if len(sys.argv) > 1 and sys.argv[1] == "--limit":
        agencies = agencies[:int(sys.argv[2])]

    routes, notes = {}, {}
    with concurrent.futures.ThreadPoolExecutor(max_workers=WORKERS) as pool:
        for aid, packed, note in pool.map(work, agencies):
            notes[aid] = note
            if packed:
                routes[aid] = packed

    doc = {
        "schema": "chioff.transit.routes.v1",
        "generated_at": datetime.now(timezone.utc).replace(microsecond=0).isoformat(),
        "generator": "tools/fetch_routes.py",
        "note": "route_id -> [short_name, mode, colour]; trailing empties trimmed. "
                "Regenerate after tools/probe_feeds.py. Delete build/gtfs-cache to refetch.",
        "routes": routes,
        "notes": notes,
    }
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w") as fh:
        json.dump(doc, fh, indent=1, sort_keys=True)
        fh.write("\n")

    total = sum(len(v) for v in routes.values())
    failed = [k for k, v in notes.items() if k not in routes]
    print("routes: %d across %d agencies (%d bytes)"
          % (total, len(routes), os.path.getsize(OUT)))
    print("  no routes for %d agencies" % len(failed))
    for k in failed[:12]:
        print("    %-58s %s" % (k, notes[k]))
    if len(failed) > 12:
        print("    ... and %d more" % (len(failed) - 12))


if __name__ == "__main__":
    main()
