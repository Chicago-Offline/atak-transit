#!/usr/bin/env python3
"""Build per-agency route-geometry files from each agency's static GTFS.

A vehicle chip tells you where a bus is. It does not tell you where the bus is
going, and at city zoom a scatter of chips on a road network is close to
unreadable -- you cannot see that six of them are the same line until you tap
each one. The line geometry is what makes the picture legible.

It cannot be baked into the APK. Deduplicated to one polyline per
(route_id, direction_id) and simplified at ~9 m, Chicago's CTA alone comes down
from 27 MB of shapes.txt to a few hundred KB; across ~105 agencies that is still
tens of megabytes against a plugin that currently ships in 113 KB. So each
agency gets its own file here, published to the repo, and the plugin pulls only
the agencies the user actually switched on.

Output: shapes/<agency id>.json   one file per agency, published for the plugin
        shapes/index.json         manifest: sizes and line counts

Cache:  build/gtfs-cache/<agency id>.zip   shared with tools/fetch_routes.py
"""
import concurrent.futures
import json
import math
import os
import sys
import zipfile
from datetime import datetime, timezone

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from fetch_routes import fetch, mode_for, read_table  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "registry", "agencies.json")
CURATED = os.path.join(ROOT, "registry", "curated.json")
RUNTIME = os.path.join(ROOT, "registry", "runtime.json")
OUTDIR = os.path.join(ROOT, "shapes")

WORKERS = 6

# Douglas-Peucker tolerance, in degrees. 0.00008 deg is about 9 m at Chicago's
# latitude -- below one lane width, so the simplified line still reads as being
# on the correct side of the street, while dropping the 20-points-per-block
# density that GTFS shapes are usually surveyed at. Measured on CTA: 27 MB of
# raw shape points to 314 KB.
EPS = 0.00008

# Encoded-polyline precision. 5 decimal places is ~1.1 m, comfortably finer
# than EPS, so the encoding never becomes the limiting error.
PRECISION = 5


def rdp(pts, eps):
    """Ramer-Douglas-Peucker, iterative.

    Recursive is the textbook form and blows the stack on real data: a single
    CTA shape can be 4,000 points, and the worst case recurses once per point.
    """
    n = len(pts)
    if n < 3:
        return list(pts)
    keep = [False] * n
    keep[0] = keep[n - 1] = True
    stack = [(0, n - 1)]
    while stack:
        lo, hi = stack.pop()
        if hi <= lo + 1:
            continue
        ax, ay = pts[lo]
        bx, by = pts[hi]
        dx, dy = bx - ax, by - ay
        denom = dx * dx + dy * dy
        best, best_d = -1, eps
        for i in range(lo + 1, hi):
            px, py = pts[i]
            if denom == 0:
                d = math.hypot(px - ax, py - ay)
            else:
                # Perpendicular distance from the point to segment lo..hi.
                t = ((px - ax) * dx + (py - ay) * dy) / denom
                t = 0.0 if t < 0 else 1.0 if t > 1 else t
                d = math.hypot(px - (ax + t * dx), py - (ay + t * dy))
            if d > best_d:
                best, best_d = i, d
        if best >= 0:
            keep[best] = True
            stack.append((lo, best))
            stack.append((best, hi))
    return [p for p, k in zip(pts, keep) if k]


def encode(pts):
    """Google encoded-polyline, precision 5.

    Chosen over a JSON array of floats purely for size: the same CTA geometry
    is roughly a third the bytes, and decoding it on device is about thirty
    lines. Deltas are varint-ish base64, so straight track costs ~2 bytes a
    point instead of ~22.
    """
    out = []
    prev_lat = prev_lon = 0
    factor = 10 ** PRECISION
    for lat, lon in pts:
        ilat = int(round(lat * factor))
        ilon = int(round(lon * factor))
        for delta in (ilat - prev_lat, ilon - prev_lon):
            v = ~(delta << 1) if delta < 0 else (delta << 1)
            while v >= 0x20:
                out.append(chr((0x20 | (v & 0x1F)) + 63))
                v >>= 5
            out.append(chr(v + 63))
        prev_lat, prev_lon = ilat, ilon
    return "".join(out)


def length_deg(pts):
    """Rough path length in degrees; only ever used to compare two shapes."""
    total = 0.0
    for i in range(1, len(pts)):
        total += math.hypot(pts[i][0] - pts[i - 1][0], pts[i][1] - pts[i - 1][1])
    return total


def shapes_from(zf):
    """shape_id -> ordered [(lat, lon)], from shapes.txt."""
    raw = {}
    for r in read_table(zf, "shapes.txt"):
        sid = r.get("shape_id") or ""
        if not sid:
            continue
        try:
            lat = float(r["shape_pt_lat"])
            lon = float(r["shape_pt_lon"])
            seq = int(float(r.get("shape_pt_sequence") or 0))
        except (KeyError, TypeError, ValueError):
            continue
        raw.setdefault(sid, []).append((seq, lat, lon))
    return {sid: [(lat, lon) for _, lat, lon in sorted(v)]
            for sid, v in raw.items()}


def patterns(zf):
    """(route_id, direction_id) -> {shape_id: trip count}, from trips.txt."""
    out = {}
    for r in read_table(zf, "trips.txt"):
        rid = (r.get("route_id") or "").strip()
        sid = (r.get("shape_id") or "").strip()
        if not rid or not sid:
            continue
        d = (r.get("direction_id") or "").strip()
        direction = 1 if d == "1" else 0
        bucket = out.setdefault((rid, direction), {})
        bucket[sid] = bucket.get(sid, 0) + 1
    return out


def route_meta(zf):
    """route_id -> (mode, colour hex), from routes.txt."""
    out = {}
    for r in read_table(zf, "routes.txt"):
        rid = (r.get("route_id") or "").strip()
        if not rid:
            continue
        color = (r.get("route_color") or "").strip().lstrip("#").upper()
        if len(color) != 6:
            color = ""
        out[rid] = (mode_for(r.get("route_type")), color)
    return out


# Populated once by load_curated_modes() before the worker pool starts.
# Deliberately not lazy: a check-then-fill inside the workers races, and the
# loser sees a half-built dict and silently publishes an unfiltered agency.
_CURATED_MODES = {}


def load_curated_modes():
    try:
        with open(CURATED) as fh:
            doc = json.load(fh)
    except (OSError, ValueError):
        return
    for e in doc.get("extra", []):
        if e.get("shape_modes"):
            _CURATED_MODES[e["id"]] = e["shape_modes"]


def mode_filter(agency):
    """Which route modes this agency row should publish, or None for all.

    Some agencies are one schedule feed split across several realtime rows.
    CTA publishes a single google_transit.zip covering both the 'L' and the
    bus network, but Train Tracker and BusTime are separate APIs with separate
    keys, so the registry carries us-il-cta-rail and us-il-cta-bus. Unfiltered,
    both rows publish the same 259 lines: a Chicago user with both switched on
    downloads the identical geometry twice, and the rail layer draws 248 bus
    routes over the eight it is supposed to show.

    Read from curated.json rather than the agency row because
    registry/agencies.json is only rewritten by probe_feeds.py, and re-probing
    105 live feeds to carry a two-key dict would spend real API quota for
    nothing. Still honoured on the agency row, so a future rebuild that does
    carry the field through works without a change here.
    """
    modes = agency.get("shape_modes")
    if modes is None:
        modes = _CURATED_MODES.get(agency["id"])
    return set(modes) if modes else None


def build(body, keep_modes=None):
    """Turn one GTFS zip into the published line list."""
    zf = zipfile.ZipFile(__import__("io").BytesIO(body))
    geom = shapes_from(zf)
    if not geom:
        raise KeyError("shapes.txt has no usable points")
    meta = route_meta(zf)
    lines, raw_points, kept_points = [], 0, 0

    for (rid, direction), counts in sorted(patterns(zf).items()):
        # Pick the longest shape, not the most-used one. The busiest pattern on
        # a line is often a short turn -- CTA's Red Line has rush-hour trips
        # that stop at Howard -- and drawing the short turn makes the line look
        # like it ends there. Short turns are geometric subsets of the full
        # pattern in practice, so the longest shape is the one that shows the
        # whole route.
        best, best_len = None, -1.0
        for sid in counts:
            pts = geom.get(sid)
            if not pts or len(pts) < 2:
                continue
            L = length_deg(pts)
            if L > best_len:
                best, best_len = pts, L
        if best is None:
            continue
        mode, color = meta.get(rid, ("bus", ""))
        if keep_modes is not None and mode not in keep_modes:
            continue
        raw_points += len(best)
        simple = rdp(best, EPS)
        if len(simple) < 2:
            continue
        kept_points += len(simple)
        row = {"r": rid, "d": direction, "p": encode(simple)}
        if color:
            row["c"] = color
        if mode != "bus":
            row["m"] = mode
        lines.append(row)

    if not lines:
        raise KeyError("no route had a usable shape")
    return lines, raw_points, kept_points


def bbox_of(lines, geom_pts):
    w = s = e = n = None
    for lat, lon in geom_pts:
        w = lon if w is None or lon < w else w
        e = lon if e is None or lon > e else e
        s = lat if s is None or lat < s else s
        n = lat if n is None or lat > n else n
    return [w, s, e, n]


def work(agency):
    aid = agency["id"]
    body, how = fetch(agency)
    if body is None:
        return aid, None, how
    try:
        lines, raw_points, kept_points = build(body, mode_filter(agency))
    except (zipfile.BadZipFile, KeyError, UnicodeError, ValueError) as e:
        return aid, None, "no shapes: %s" % (e,)

    doc = {
        "schema": "chioff.transit.shapes.v1",
        "agency": aid,
        "generated_at": datetime.now(timezone.utc).replace(microsecond=0).isoformat(),
        "generator": "tools/fetch_shapes.py",
        "encoding": "polyline5",
        "simplify_deg": EPS,
        "lines": lines,
    }
    os.makedirs(OUTDIR, exist_ok=True)
    path = os.path.join(OUTDIR, aid + ".json")
    blob = json.dumps(doc, separators=(",", ":"), sort_keys=True) + "\n"
    with open(path, "w") as fh:
        fh.write(blob)
    note = "%s, %d lines, %d->%d pts, %d KB" % (
        how, len(lines), raw_points, kept_points, len(blob) // 1024)
    return aid, {"lines": len(lines), "bytes": len(blob),
                 "points": kept_points}, note


def main():
    load_curated_modes()
    with open(SRC) as fh:
        full = json.load(fh)
    offered = None
    if os.path.exists(RUNTIME):
        with open(RUNTIME) as fh:
            offered = {a["id"] for a in json.load(fh)["agencies"]}

    agencies = [a for a in full["agencies"]
                if (a.get("probe") or {}).get("verdict") != "dead"
                and a.get("static_gtfs")
                and (offered is None or a["id"] in offered)]

    only = None
    if len(sys.argv) > 2 and sys.argv[1] == "--only":
        only = set(sys.argv[2].split(","))
        agencies = [a for a in agencies if a["id"] in only]
    elif len(sys.argv) > 2 and sys.argv[1] == "--limit":
        agencies = agencies[:int(sys.argv[2])]

    index, notes = {}, {}
    with concurrent.futures.ThreadPoolExecutor(max_workers=WORKERS) as pool:
        for aid, entry, note in pool.map(work, agencies):
            notes[aid] = note
            if entry:
                index[aid] = entry

    # Only rewrite the manifest on a full run; a --only run would otherwise
    # drop every agency it did not look at.
    if only is None and len(sys.argv) <= 1:
        os.makedirs(OUTDIR, exist_ok=True)
        manifest = {
            "schema": "chioff.transit.shapes.index.v1",
            "generated_at": datetime.now(timezone.utc).replace(microsecond=0).isoformat(),
            "generator": "tools/fetch_shapes.py",
            "encoding": "polyline5",
            "agencies": index,
        }
        with open(os.path.join(OUTDIR, "index.json"), "w") as fh:
            json.dump(manifest, fh, indent=1, sort_keys=True)
            fh.write("\n")

    total_bytes = sum(v["bytes"] for v in index.values())
    total_lines = sum(v["lines"] for v in index.values())
    print("shapes: %d lines across %d agencies, %.1f MB total"
          % (total_lines, len(index), total_bytes / 1048576.0))
    if index:
        big = sorted(index.items(), key=lambda kv: -kv[1]["bytes"])[:8]
        print("  largest:")
        for k, v in big:
            print("    %-46s %6d KB  %4d lines" % (k, v["bytes"] // 1024, v["lines"]))
    failed = [k for k in notes if k not in index]
    print("  no shapes for %d agencies" % len(failed))
    for k in failed[:10]:
        print("    %-46s %s" % (k, notes[k]))
    if len(failed) > 10:
        print("    ... and %d more" % (len(failed) - 10))


if __name__ == "__main__":
    main()
