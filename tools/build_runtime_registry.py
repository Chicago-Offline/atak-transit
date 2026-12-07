#!/usr/bin/env python3
"""Build the slim on-device registry asset from registry/agencies.json.

The full registry carries probe evidence, MDB ids and override prose -- useful
to a human reviewing a feed, dead weight inside an APK. This strips it to what
the plugin actually dereferences at runtime and drops agencies we know are dead.

Output: plugin/app/src/main/assets/transit-registry.json
        registry/runtime.json   (same bytes, committed for remote hosting)
"""
import json
import os
from datetime import datetime, timezone

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "registry", "agencies.json")
CURATED = os.path.join(ROOT, "registry", "curated.json")
OUT_ASSET = os.path.join(ROOT, "plugin", "app", "src", "main", "assets", "transit-registry.json")
OUT_REG = os.path.join(ROOT, "registry", "runtime.json")

# Protocols the on-device engine can actually decode today. Everything else is
# carried in the registry so the UI can say "known feed, no adapter yet" rather
# than silently hiding the agency.
# Protocols the plugin can actually decode. Anything else ships in the registry
# so the UI can explain itself, but is marked unsupported and never polled.
# ttpositions is CTA Train Tracker's own ctatt document; see TtPositions.java.
# amtraker is the keyless Amtraker v3 intercity-rail JSON; see Amtraker.java.
SUPPORTED = {"gtfs-rt", "ttpositions", "amtraker"}


def tally_of(agencies):
    """Verdict histogram derived from the entries themselves.

    The tally stored in registry/agencies.json is written by probe_feeds.py at
    probe time. Agencies merged in afterwards (the amtraker family was) carry
    their own probe verdict but are not reflected in that stored tally, so it
    silently under-counts. Always derive; never trust the stored copy.
    """
    counts = {}
    for a in agencies:
        verdict = (a.get("probe") or {}).get("verdict")
        if verdict:
            counts[verdict] = counts.get(verdict, 0) + 1
    return counts


def main():
    with open(SRC) as fh:
        full = json.load(fh)
    with open(CURATED) as fh:
        curated = json.load(fh)

    # Recompute from entries and self-heal a drifted tally in the source.
    source_tally = tally_of(full["agencies"])
    if full.get("tally") != source_tally:
        stored = full.get("tally") or {}
        drift = {k: source_tally.get(k, 0) - stored.get(k, 0)
                 for k in set(source_tally) | set(stored)
                 if source_tally.get(k, 0) != stored.get(k, 0)}
        print("WARNING: stored tally in registry/agencies.json was stale")
        print("  stored:     %s (sum %d)" % (stored, sum(stored.values())))
        print("  recomputed: %s (sum %d)" % (source_tally, sum(source_tally.values())))
        print("  drift:      %s" % drift)
        full["tally"] = source_tally
        # indent=1 + ascii escapes match the committed formatting of
        # registry/agencies.json. Anything else reformats all ~6k lines and
        # buries the one value that actually changed.
        with open(SRC, "w") as fh:
            json.dump(full, fh, indent=1)
            fh.write("\n")
        print("  rewrote %s with the derived tally" % SRC)

    metros = {}
    for meta in curated.get("metros", []):
        metros[meta["metro"]] = {
            "name": meta.get("city", meta["metro"]),
            "center": meta["center"],
        }

    out = []
    skipped_dead = 0
    skipped_no_vp = 0
    for a in full["agencies"]:
        verdict = (a.get("probe") or {}).get("verdict")
        if verdict == "dead":
            skipped_dead += 1
            continue
        feeds = a.get("feeds") or {}
        vp = feeds.get("vehicle_positions")
        if not vp:
            skipped_no_vp += 1
            continue
        auth = a.get("auth") or {}
        row = {
            "id": a["id"],
            "metro": a["metro"],
            "city": a["city"],
            "name": a["name"],
            "region": a.get("region"),
            "protocol": a["protocol"],
            "supported": a["protocol"] in SUPPORTED,
            "vp": vp,
            "auth": auth.get("mode", "none"),
            "status": verdict,
        }
        if auth.get("param"):
            row["param"] = auth["param"]
        if auth.get("signup"):
            row["signup"] = auth["signup"]
        if auth.get("public_test_key"):
            row["test_key"] = auth["public_test_key"]
        if a.get("bbox"):
            row["bbox"] = [round(float(v), 5) for v in a["bbox"]]
        out.append(row)

    out.sort(key=lambda r: (r["metro"], r["name"]))
    doc = {
        "schema": "chioff.transit.runtime.v1",
        "generated_at": datetime.now(timezone.utc).replace(microsecond=0).isoformat(),
        "generator": "tools/build_runtime_registry.py",
        "source_generated_at": full.get("generated_at"),
        "source_tally": source_tally,
        "source_agencies": len(full["agencies"]),
        "source_metros": len({a.get("metro") for a in full["agencies"]}),
        "metros": metros,
        "agencies": out,
    }

    os.makedirs(os.path.dirname(OUT_ASSET), exist_ok=True)
    blob = json.dumps(doc, indent=1, sort_keys=False) + "\n"
    for path in (OUT_ASSET, OUT_REG):
        with open(path, "w") as fh:
            fh.write(blob)

    by_status = {}
    for r in out:
        by_status[r["status"]] = by_status.get(r["status"], 0) + 1
    print("agencies: %d (%d bytes)" % (len(out), len(blob)))
    print("  by status: %s" % by_status)
    print("  unsupported protocol: %d" % sum(1 for r in out if not r["supported"]))
    print("  dropped dead: %d, no vehicle_positions: %d" % (skipped_dead, skipped_no_vp))
    print("wrote %s" % OUT_ASSET)
    print("wrote %s" % OUT_REG)


if __name__ == "__main__":
    main()
