#!/usr/bin/env python3
"""Download the MobilityData catalog CSV used to seed candidate feeds.

Source: MobilityData mobility-database-catalogs (CC0). We pin nothing — the point
of the build step is that it is re-runnable and the probe decides what is real.
"""

import pathlib
import sys
import urllib.request

CATALOG = "https://storage.googleapis.com/storage/v1/b/mdb-csv/o/sources.csv?alt=media"
OUT = pathlib.Path(__file__).resolve().parents[1] / "build" / "mdb_sources.csv"


def main():
    OUT.parent.mkdir(parents=True, exist_ok=True)
    req = urllib.request.Request(CATALOG, headers={"User-Agent": "atak-transit-registry/0.1"})
    with urllib.request.urlopen(req, timeout=90) as r:
        data = r.read()
    OUT.write_bytes(data)
    print(f"wrote {OUT} ({len(data):,} bytes, {data.count(chr(10).encode()):,} lines)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
