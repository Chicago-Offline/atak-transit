#!/usr/bin/env bash
# Offline regression check for the on-device GTFS-Realtime decoder.
#
# The plugin decodes protobuf by hand (see plugin/.../Pb.java) to avoid shipping
# a protobuf runtime. That decision is only safe if the walker is tested against
# real feeds, so this compiles the three decoder classes with plain javac --
# none of them touch Android -- fetches live vehicle feeds, and prints what came
# out. It caught an evaluation-order bug in Pb.skip() that made every nested
# message decode as empty while the top-level entity count still looked right.
#
# Usage: tools/decode_check.sh [feed-url ...]
#        tools/decode_check.sh            # uses a default set of open feeds
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SRC="$ROOT/plugin/app/src/main/java/com/atakmap/android/transit/plugin"
WORK="${TMPDIR:-/tmp}/atak-transit-decode"
PKG="$WORK/com/atakmap/android/transit/plugin"

JAVAC="${JAVA_HOME:+$JAVA_HOME/bin/}javac"
JAVA="${JAVA_HOME:+$JAVA_HOME/bin/}java"

DEFAULT_FEEDS=(
  "https://cdn.mbta.com/realtime/VehiclePositions.pb"
  "https://www.rtd-denver.com/files/gtfs-rt/VehiclePosition.pb"
  "https://s3.amazonaws.com/commtrans-realtime-prod/vehiclepositions.pb"
  "https://bustime.ttc.ca/gtfsrt/vehicles"
)

rm -rf "$WORK"
mkdir -p "$PKG"
cp "$SRC/Pb.java" "$SRC/GtfsRt.java" "$SRC/Vehicle.java" "$PKG/"

# Vehicle.callsign() takes an Agency, and the real Agency needs org.json. A stub
# keeps this harness free of any Android or JSON dependency.
cat > "$PKG/Agency.java" <<'JAVA'
package com.atakmap.android.transit.plugin;

final class Agency {
    String shortName() {
        return "TEST";
    }
}
JAVA

cat > "$PKG/Harness.java" <<'JAVA'
package com.atakmap.android.transit.plugin;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;

public class Harness {
    public static void main(String[] args) throws Exception {
        int failures = 0;
        for (String path : args) {
            byte[] data = Files.readAllBytes(Paths.get(path));
            long t0 = System.nanoTime();
            GtfsRt.Result r = GtfsRt.parse(data, "test");
            long ms = (System.nanoTime() - t0) / 1000000L;

            Set<String> uids = new HashSet<>();
            int withRoute = 0, withBearing = 0, withLabel = 0;
            for (Vehicle v : r.vehicles) {
                uids.add(v.uid());
                if (v.routeId != null && !v.routeId.isEmpty()) withRoute++;
                if (!Float.isNaN(v.bearing)) withBearing++;
                if (v.label != null && !v.label.isEmpty()) withLabel++;
            }

            System.out.println(path + "  bytes=" + data.length + "  parse=" + ms + "ms");
            System.out.println("  vehicles=" + r.vehicles.size()
                    + " uniqueUids=" + uids.size()
                    + " noFix=" + r.droppedNoFix
                    + " nonVehicleEntities=" + r.skippedEntities
                    + " feedTs=" + r.feedTimestamp);
            System.out.println("  withRoute=" + withRoute
                    + " withBearing=" + withBearing
                    + " withLabel=" + withLabel);
            for (int i = 0; i < Math.min(3, r.vehicles.size()); i++) {
                Vehicle v = r.vehicles.get(i);
                System.out.println("  ex: uid=" + v.uid()
                        + " chip=" + v.shortLabel()
                        + " route=" + v.routeId
                        + " lat=" + v.lat + " lon=" + v.lon
                        + " brg=" + v.bearing);
            }

            // A feed that decodes to zero vehicles but carries entities is the
            // signature of a broken walker, not a quiet agency.
            if (r.vehicles.isEmpty() && r.skippedEntities > 0) {
                System.out.println("  FAIL: " + r.skippedEntities
                        + " entities decoded but no vehicle positions");
                failures++;
            }
            if (!r.vehicles.isEmpty() && uids.size() != r.vehicles.size()) {
                System.out.println("  FAIL: duplicate uids would collapse markers");
                failures++;
            }
            if (!r.vehicles.isEmpty() && r.feedTimestamp == 0) {
                System.out.println("  WARN: feed header carried no timestamp");
            }
        }
        if (failures > 0) {
            System.out.println("FAILURES: " + failures);
            System.exit(1);
        }
        System.out.println("OK");
    }
}
JAVA

"$JAVAC" -d "$WORK/out" "$PKG"/*.java

feeds=("$@")
if [ ${#feeds[@]} -eq 0 ]; then
  feeds=("${DEFAULT_FEEDS[@]}")
fi

files=()
i=0
for url in "${feeds[@]}"; do
  i=$((i + 1))
  out="$WORK/feed$i.pb"
  # -L matters: RTD serves a redirect page without it.
  if curl -sSL --max-time 60 -o "$out" "$url" && [ -s "$out" ]; then
    echo "fetched $url -> $(wc -c < "$out" | tr -d ' ') bytes"
    files+=("$out")
  else
    echo "SKIP (fetch failed): $url"
  fi
done

if [ ${#files[@]} -eq 0 ]; then
  echo "no feeds fetched; nothing to check"
  exit 1
fi

"$JAVA" -cp "$WORK/out" com.atakmap.android.transit.plugin.Harness "${files[@]}"
