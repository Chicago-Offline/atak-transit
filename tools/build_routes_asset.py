#!/usr/bin/env python3
"""Build the slim on-device route-lookup asset from build/routes.json.

A GTFS-RT VehiclePosition names its route with an internal route_id. South Bend
emits 7900 for the bus riders call the 4. Without routes.txt the map can only
draw the id, pick a colour from a hash of the agency name, and guess the mode.

build/routes.json carries every agency we could fetch, pretty-printed, with
per-agency fetch notes. This strips it to the agencies the runtime registry
actually offers, drops the notes, and writes it compact: the asset is read by a
parser, not a reviewer, and the pretty copy costs 130 KB of APK for nothing.

Output: plugin/app/src/main/assets/transit-routes.json
        registry/routes-runtime.json   (same bytes, committed for remote hosting)
"""
import json
import os
from datetime import datetime, timezone

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "build", "routes.json")
REG = os.path.join(ROOT, "registry", "runtime.json")
OUT_ASSET = os.path.join(ROOT, "plugin", "app", "src", "main", "assets", "transit-routes.json")
OUT_REG = os.path.join(ROOT, "registry", "routes-runtime.json")


def main():
    with open(SRC) as fh:
        src = json.load(fh)
    with open(REG) as fh:
        runtime = json.load(fh)

    offered = {a["id"] for a in runtime["agencies"]}
    routes = {k: v for k, v in src["routes"].items() if k in offered}
    missing = sorted(offered - set(routes))

    doc = {
        "schema": "chioff.transit.routes.v1",
        "generated_at": datetime.now(timezone.utc).replace(microsecond=0).isoformat(),
        "generator": "tools/build_routes_asset.py",
        "source_generated_at": src.get("generated_at"),
        "routes": routes,
    }

    os.makedirs(os.path.dirname(OUT_ASSET), exist_ok=True)
    blob = json.dumps(doc, separators=(",", ":"), sort_keys=True) + "\n"
    for path in (OUT_ASSET, OUT_REG):
        with open(path, "w") as fh:
            fh.write(blob)

    total = sum(len(v) for v in routes.values())
    modes = {}
    coloured = 0
    for table in routes.values():
        for row in table.values():
            mode = row[1] if len(row) > 1 and row[1] else "bus"
            modes[mode] = modes.get(mode, 0) + 1
            if len(row) > 2 and row[2]:
                coloured += 1
    print("routes: %d across %d agencies (%d bytes)" % (total, len(routes), len(blob)))
    print("  by mode: %s" % dict(sorted(modes.items(), key=lambda kv: -kv[1])))
    print("  with a GTFS colour: %d (%.0f%%)" % (coloured, 100.0 * coloured / max(1, total)))
    print("  no route table for %d of %d offered agencies" % (len(missing), len(offered)))
    for k in missing[:10]:
        print("    %s" % k)
    if len(missing) > 10:
        print("    ... and %d more" % (len(missing) - 10))
    print("wrote %s" % OUT_ASSET)
    print("wrote %s" % OUT_REG)


if __name__ == "__main__":
    main()
