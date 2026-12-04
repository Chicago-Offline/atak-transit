#!/usr/bin/env python3
"""Turn the MobilityData catalog into a candidate list for the major metros.

Two things about MDB that are easy to get wrong and silently yield nothing:

  1. `data_type` for realtime is "gtfs-rt" (hyphen), not "gtfs_rt".
  2. **Realtime rows carry no location.** Every geography column is blank on a
     gtfs-rt row; it points at its static sibling via `static_reference`, and the
     static row holds country / municipality / bounding box. You must join.

Also: `entity_type` can be a pipe list ("vp|tu|sa"), and rows can be marked
deprecated or inactive — those are dropped here rather than probed.

MDB is the seed, not the truth. Anything that lands here still has to survive
tools/probe_feeds.py before it reaches registry/agencies.json.
"""

import csv
import json
import math
import pathlib
import sys

ROOT = pathlib.Path(__file__).resolve().parents[1]
CSV_IN = ROOT / "build" / "mdb_sources.csv"
CURATED = ROOT / "registry" / "curated.json"
OUT = ROOT / "build" / "candidates.json"

COUNTRIES = {"US", "CA"}
DEAD_STATUS = {"deprecated", "inactive"}
KIND_BY_ENTITY = {"vp": "vehicle_positions", "tu": "trip_updates", "sa": "alerts"}


def norm(s):
    return (s or "").strip()


def bbox(row):
    try:
        return [
            float(row["location.bounding_box.minimum_longitude"]),
            float(row["location.bounding_box.minimum_latitude"]),
            float(row["location.bounding_box.maximum_longitude"]),
            float(row["location.bounding_box.maximum_latitude"]),
        ]
    except (KeyError, TypeError, ValueError):
        return None


RADIUS_KM = 75.0


def haversine_km(lon1, lat1, lon2, lat2):
    r = 6371.0
    p1, p2 = math.radians(lat1), math.radians(lat2)
    dp = p2 - p1
    dl = math.radians(lon2 - lon1)
    a = math.sin(dp / 2) ** 2 + math.cos(p1) * math.cos(p2) * math.sin(dl / 2) ** 2
    return 2 * r * math.asin(math.sqrt(a))


def match_metro_geo(box, metros):
    """Assign by distance from the bbox centroid to a metro center.

    This is the primary path and the only trustworthy one. Substring matching on
    operator names put Cincinnati Metro, Valley Metro and Metro St. Louis into
    Houston, and Des Moines Area Regional Transit into Dallas, because "Metro"
    and "DART" are not city names.
    """
    if not box:
        return None, None
    clon = (box[0] + box[2]) / 2.0
    clat = (box[1] + box[3]) / 2.0
    best, best_km = None, None
    for m in metros:
        # National carriers (Amtrak, Via) are metros only so the pane has
        # somewhere to file them. Their centers are arbitrary interior points
        # -- Amtrak's sits in rural Kansas -- and RADIUS_KM is 75, so leaving
        # them in the search would let a stray plains agency match the country
        # instead of being dropped. They are opted out, never auto-assigned.
        if m.get("geo_match") is False:
            continue
        center = m.get("center")
        if not center:
            continue
        km = haversine_km(clon, clat, center[0], center[1])
        if best_km is None or km < best_km:
            best, best_km = m, km
    if best is None or best_km > RADIUS_KM:
        return None, best_km
    return best, best_km


def match_metro_alias(text, metros):
    """Fallback only: feeds whose static sibling has no bounding box."""
    hay = text.lower()
    for m in metros:
        if m.get("geo_match") is False:
            continue
        for alias in m["aliases"]:
            if alias.lower() in hay:
                return m
    return None


def main():
    if not CSV_IN.exists():
        print(f"missing {CSV_IN} — run tools/fetch_catalog.py first", file=sys.stderr)
        return 1

    curated = json.loads(CURATED.read_text())
    metros = curated["metros"]
    by_metro = {m["metro"]: m for m in metros}

    with CSV_IN.open(newline="", encoding="utf-8") as fh:
        rows = list(csv.DictReader(fh))

    static_by_id = {norm(r["mdb_source_id"]): r for r in rows if norm(r["data_type"]) == "gtfs"}

    agencies = {}
    counts = {"rt_rows": 0, "dead": 0, "no_location": 0, "wrong_country": 0,
              "no_metro": 0, "no_url": 0, "kept": 0}

    for row in rows:
        if norm(row.get("data_type")) != "gtfs-rt":
            continue
        counts["rt_rows"] += 1

        if norm(row.get("status")).lower() in DEAD_STATUS:
            counts["dead"] += 1
            continue

        static = static_by_id.get(norm(row.get("static_reference")))
        if static is None:
            counts["no_location"] += 1
            continue
        if norm(static.get("location.country_code")) not in COUNTRIES:
            counts["wrong_country"] += 1
            continue

        provider = norm(row.get("provider")) or norm(row.get("name")) or "unknown"
        box = bbox(static)
        metro, km = match_metro_geo(box, metros)
        how = "geo"
        if metro is None and box is None:
            metro = match_metro_alias(" ".join([
                provider,
                norm(row.get("name")),
                norm(static.get("provider")),
                norm(static.get("location.municipality")),
            ]), metros)
            how = "alias"
        if metro is None:
            counts["no_metro"] += 1
            continue

        url = norm(row.get("urls.direct_download")) or norm(row.get("urls.latest"))
        kinds = [KIND_BY_ENTITY[e] for e in norm(row.get("entity_type")).split("|")
                 if e in KIND_BY_ENTITY]
        if not url or not kinds:
            counts["no_url"] += 1
            continue

        key = f"{metro['metro']}::{provider}"
        entry = agencies.setdefault(key, {
            "id": None,
            "metro": metro["metro"],
            "city": metro["city"],
            "name": provider,
            "region": ", ".join(x for x in [
                norm(static.get("location.subdivision_name")),
                norm(static.get("location.country_code")),
            ] if x),
            "protocol": "gtfs-rt",
            "feeds": {},
            "auth": {"mode": "none"},
            "bbox": box,
            "assigned_by": how,
            "km_from_metro_center": round(km, 1) if km is not None else None,
            "static_gtfs": norm(static.get("urls.direct_download")) or None,
            "source": "mobilitydatabase",
            "mdb_ids": [],
        })
        for kind in kinds:
            entry["feeds"].setdefault(kind, url)
        entry["mdb_ids"].append(norm(row.get("mdb_source_id")))
        if entry["bbox"] is None:
            entry["bbox"] = bbox(static)

        auth_type = norm(row.get("urls.authentication_type"))
        if auth_type in ("1", "2") and entry["auth"]["mode"] == "none":
            entry["auth"] = {
                "mode": "query_key" if auth_type == "1" else "header_key",
                "param": norm(row.get("urls.api_key_parameter_name")) or None,
                "signup": norm(row.get("urls.authentication_info")) or None,
            }
        counts["kept"] += 1

    out = list(agencies.values())

    # Hand overrides for upstream catalog defects. Applied before ids are
    # computed, because the id embeds the metro.
    overrides = curated.get("overrides", {})
    for e in out:
        ov = overrides.get(e["name"])
        if not ov:
            continue
        for frm, to in ov.get("url_replace", []):
            e["feeds"] = {k: v.replace(frm, to) for k, v in e["feeds"].items()}
        if "metro" in ov:
            m = by_metro[ov["metro"]]
            e["metro"], e["city"] = m["metro"], m["city"]
            e["assigned_by"] = "override"
            e["km_from_metro_center"] = None
        if "bbox" in ov:
            e["bbox"] = ov["bbox"]
        if "static_gtfs" in ov:
            e["static_gtfs"] = ov["static_gtfs"]
        e["override_reason"] = ov.get("why")

    for e in out:
        slug = "".join(c if c.isalnum() else "-" for c in e["name"].lower()).strip("-")
        while "--" in slug:
            slug = slug.replace("--", "-")
        e["id"] = f"{e['metro']}-{slug}"[:64]

    for extra in curated["extra"]:
        e = dict(extra)
        m = by_metro.get(e["metro"], {})
        e.setdefault("city", m.get("city", ""))
        e.setdefault("region", "")
        e.setdefault("bbox", None)
        e.setdefault("static_gtfs", None)
        e["source"] = "curated"
        out.append(e)

    out.sort(key=lambda e: (e["city"], e["name"]))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps(out, indent=2, ensure_ascii=False) + "\n")

    print(f"candidates: {len(out)} agencies across {len({e['metro'] for e in out})} metros")
    print(f"  from MDB : {sum(1 for e in out if e['source'] == 'mobilitydatabase')}")
    print(f"  curated  : {sum(1 for e in out if e['source'] == 'curated')}")
    print("  rt rows seen {rt_rows}; dropped {dead} dead, {no_location} unjoinable, "
          "{wrong_country} non-US/CA, {no_metro} outside target metros, "
          "{no_url} unusable".format(**counts))
    print(f"wrote {OUT}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
