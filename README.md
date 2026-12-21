<p align="center">
  <img src="branding/logo-wordmark-1600-dark.png" alt="atak-transit" width="420">
</p>

# atak-transit

Live public-transit vehicles as ATAK map items, fed by an evidence-backed agency registry.

**Status: beta. The plugin reads the registry, polls GTFS-Realtime, and draws live
vehicles and route lines on the ATAK map — 122 agencies across North America and
Europe.** Builds and loads clean on ATAK-CIV 5.8 and 5.9. Every map item is marked
`nevercot`: the plugin emits no CoT, ever, so transit traffic never reaches a TAK
server or a teammate's screen. See [docs/PRIVACY-NETWORK-DISCLOSURE.md](docs/PRIVACY-NETWORK-DISCLOSURE.md).

## Why a registry instead of a Chicago tracker

This started as "put CTA buses on the map." It should not be built that way. Realtime
transit is a *protocol* problem, not a city problem — GTFS-Realtime is one wire format
that agencies around the world publish. The city-specific part is
a URL and sometimes a key, which belongs in data, not in code.

So the deliverable is split:

- `registry/agencies.json` — every agency we know of in a target metro, its feed URLs,
  its auth mode, its bounding box, and **a probe result proving whether that feed
  answered**. Regenerable from scratch.
- the plugin — one GTFS-RT engine, plus adapters for the handful of agencies that
  predate the standard, consuming the registry at runtime.

A dead agency URL then becomes a data fix, not an APK release and a tak.gov signing
round-trip.

## The pipeline

```bash
python3 tools/fetch_catalog.py      # MobilityData catalog CSV -> build/
python3 tools/build_candidates.py   # filter + geo-assign to target metros -> build/
python3 tools/probe_feeds.py        # probe every feed -> registry/ + docs/
```

No third-party Python dependencies, by design: a registry build that needs a protobuf
runtime is a registry build that rots. `tools/gtfsrt_scan.py` walks the GTFS-RT wire
format directly — enough to count entities and pull the first vehicle's position.

## What the probe actually asserts

`open` means: the feed answered **200**, the body **decoded as GTFS-Realtime**, and it
contained **at least one entity**, at the timestamp recorded in the row.

The other verdicts exist because collapsing them into "dead" destroys information:

| verdict | meaning |
|---|---|
| `open` | answered, decoded, had entities |
| `needs_key` | credentialed; not probed without a key |
| `empty` | valid GTFS-RT, zero entities — often just an agency that does not run at night |
| `unreachable` | the network between here and the agency failed, not the agency |
| `dead` | our URL is wrong or the endpoint is gone |
| `suspect` | answered with vehicles outside the agency's own bounding box |

It does not mean the agency will be up tomorrow, that the license permits redistribution,
or that the data is good. And `dead` means *our URL failed* — never read it as "this
agency has no realtime feed."

Vehicle positions are additionally geo-checked: the first vehicle's lat/lon is compared
against the agency bounding box from its static GTFS sibling, so a feed that returns 200
with buses in the wrong state is flagged `suspect` rather than counted as coverage.

## Current coverage

See `docs/PROBE-REPORT.md` (generated). The registry has **129 agencies across 45
metros — 62 open with no personal credential, 56 credentialed, 2 empty, 8 unreachable,
1 dead.** The seven new international feeds were checked on 2026-12-09; older
observations retain their individual probe timestamps.

That is the full registry. The on-device asset is smaller — 122 agencies — because
`build_runtime_registry.py` drops the `dead` row and the six agencies with no
`vehicle_positions` feed. Counts are derived from the entries at build time, so a
merge that adds agencies without a re-probe can no longer leave the tally behind.

Largest open feeds include Translink South East Queensland (~1,200 vehicles), TTC
Toronto (~1,300 vehicles), Adelaide Metro (~440), Valley Metro Phoenix (~530),
King County Metro (~366), MBTA (~328), Metro Transit MSP (~326), RTD Denver (~316),
Capital Metro Austin (~275), Greater Cleveland RTA (~232).

Protocols beyond GTFS-RT have adapters in the prober — BusTime/TrueTime (CTA bus,
Pittsburgh PRT), CTA Train Tracker, SIRI (MTA Bus Time) and OneBusAway. They only run
when a key is in the environment as `ATAK_TRANSIT_KEY_<ID>`; the registry row names the
exact variable that would unlock each one. Puget Sound OneBusAway verifies today on the
public `TEST` key and reports 9 covered agencies.

The international additions cover Brisbane and South East Queensland, Adelaide,
Helsinki, Lisbon, Rome, Bordeaux, and Venice. Bordeaux uses a publicly published
open-data identifier in its feed URL, not a user key. Rome has live vehicles but no
bundled route table or shapes pending confirmation of static-data redistribution
terms. Most Venice water vehicles observed during the probe did not provide a route
ID, so their route labels and mode filtering cannot be resolved.

### International data attribution

The bundled route tables and hosted route shapes are derived from public GTFS data
retrieved on 2026-12-09:

| Source | Attribution and terms |
|---|---|
| Translink South East Queensland | © State of Queensland (Department of Transport and Main Roads), 2026; [CC BY 4.0 and terms](https://translink.com.au/about-translink/open-data). |
| Adelaide Metro | Adelaide Metro - Department of Planning Transport and Infrastructure, South Australia; [Creative Commons Attribution](https://data.sa.gov.au/data/dataset/https-gtfs-adelaidemetro-com-au/resource/000fc9b9-5feb-4a44-9738-4986da04bedb). |
| Helsinki Region Transport | © HSL 2026; [CC BY 4.0](https://www.hsl.fi/en/hsl/open-data). |
| Carris Metropolitana | © Carris Metropolitana; [CC BY 4.0](https://github.com/carrismetropolitana/gtfs). |
| Bordeaux Métropole / TBM | © Bordeaux Métropole, 2026; [Licence Ouverte](https://www.data.gouv.fr/datasets/offres-de-services-bus-tram-et-scolaire-au-format-gtfs-netex-gtfs-rt-siri-lite). |
| ACTV Venice | © ACTV S.p.A.; [CC BY](https://dati.venezia.it/?q=content/actv-general-transit-feed-specification-gtfs). |

The tables retain route identifiers, names, modes and colours; the shapes are
deduplicated and simplified from the original geometry. Neither is an unchanged GTFS
distribution. Refer to the linked terms for the original datasets.

Chicago is *not* in the open set. CTA bus and rail are separate keyed APIs in the BusTime
and TrainTracker families — which is the reason this repo exists in Chicago-Offline and
not somewhere else.

## Two traps already hit, recorded so nobody re-finds them

1. MobilityData's `data_type` for realtime is `gtfs-rt` with a hyphen. Filtering on
   `gtfs_rt` silently returns zero rows.
2. **Realtime rows in that catalog carry no location at all** — every geography column is
   blank. Location lives on the static sibling referenced by `static_reference`; you must
   join or you get nothing.
3. **A probe host's own egress will lie to you.** This machine routes through a local
   proxy that rejects plain `http://`, returning 502 with a ~55 byte error page. Twenty
   agencies looked dead that way. York Region answers 502 on `http` and 200 with 6.5 KB
   on `https` from the same machine, same second. The prober now upgrades to `https`
   first, records which scheme actually worked (14 agencies needed it), and classifies
   small 5xx bodies as `unreachable` rather than `dead`.

And one design trap: assigning agencies to metros by matching their names is wrong.
"Metro" matched Cincinnati Metro, Valley Metro and Metro St. Louis into Houston; "DART"
matched Des Moines Area Regional Transit into Dallas. Assignment is geographic — nearest
metro center within 75 km of the bbox centroid — with name aliases only as a fallback for
feeds that have no bounding box.

## Building the plugin

```bash
cd plugin
JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home \
ANDROID_HOME=$HOME/Library/Android/sdk \
  ./gradlew assembleCivDebug
```

Requires `plugin/local.properties` (untracked) with `sdk.dir` and `sdk.path`. Copy
`plugin/template.local.properties` or see the comments in the generated file.

Built against **ATAK CIV SDK 5.8.0.10**, extracted to `~/src/atak-civ-sdk/`. Output:
`ATAK-Plugin-transit-0.1-<sha>-5.8.0-civ-debug.apk`, package
`com.atakmap.android.transit.plugin`, gated to `com.atakmap.app@5.8.0.CIV`.

### Build traps, recorded

- **The offline SDK property is `sdk.path`, not `offlinePath`.** `offlinePath` appears in
  takdev's bytecode and looks right. Setting it leaves takdev silently in Maven mode,
  where it reaches for artifacts.tak.gov, fails, prints `Skipping civDebug` for every
  variant, and keeps going as if nothing happened. Correct wiring logs
  `Configuring Offline TakDev plugin build`. Verified with `javap` on
  `atak-gradle-takdev.jar`.
- **Do not set `takrepo.url`** unless you have tak.gov artifactory credentials — it
  switches takdev into DevKit mode and the build then requires them.
- `rootProject.name` in `settings.gradle` is load-bearing: it feeds `archivesBaseName`
  and the proguard `-repackageclasses atakplugin.<name>` namespace. It must be set
  *after* the `pluginManagement {}` block, which Gradle requires to be the first
  statement in the file.
- JDK 17. The SDK's own Java is irrelevant; AGP here rejects newer JDKs.

## What the plugin does on device

The APK is ~132 KB with the registry baked in. Flow:

1. `Registry` loads `assets/transit-registry.json` (122 agencies, 45 metros), then
   prefers a cached remote copy, then a configured remote URL. A download that parses
   to zero agencies is discarded — the shipped copy is never replaced by garbage.
2. The pane lists agencies within 120 km of the map centre, nearest first, with the
   desktop probe verdict so you know before you switch one on whether it is open,
   needs a key, or was unreachable. Anything already enabled stays listed even after
   you pan away, so you can always find it to turn it off.
3. `TransitController` polls each enabled agency on a low-priority daemon pool,
   default every 30 s. Per-agency API keys are entered in the pane and stored in
   ATAK's shared preferences — nothing is baked into the APK.
4. `GtfsRt` decodes VehiclePositions and `TransitLayer` draws them.

### Vehicles are local map furniture, never CoT

Every marker is created with `nevercot` and `addToObjList=false`, in a dedicated
`Transit` map group, with staleness expiry. TTC alone publishes ~1,300 vehicles; at a
30 s poll that is ~2,600 CoT events a minute onto a TAK server, which is how you get
removed from someone's network. Viewport clipping and a per-agency ceiling (default
600, nearest-to-centre kept) are the second line of defence.

### No protobuf runtime

`Pb.java` walks the GTFS-Realtime wire format directly, the same way
`tools/gtfsrt_scan.py` does on the desktop side. protobuf-javalite plus generated
bindings would add roughly a megabyte to a plugin that reads six fields out of a
`VehiclePosition`.

🔴 **This decision is only safe because the walker is tested against real feeds.**
`tools/decode_check.sh` compiles `Pb`/`GtfsRt`/`Vehicle` with plain `javac` — none of
them touch Android — fetches live feeds and asserts on the output:

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home \
  ./tools/decode_check.sh
```

Verified 2026-12-02 against MBTA (309 vehicles), RTD Denver (295), Community Transit
(81) and TTC Toronto (1,237) — all unique UIDs, zero bad fixes, TTC parsed in 21 ms.

### The bug this caught

First run decoded 309 MBTA entities and **zero** vehicles. Cause, in `Pb.skip()`:

```java
pos = Math.min(end, pos + clampLen((int) varint()));   // WRONG
```

Java evaluates `pos` before the call that advances it, so the length prefix is never
consumed and every nested message decodes as empty — while the top-level entity count
still looks perfectly correct. It must be two statements. A device-only test would
have shown "no vehicles" and sent me hunting the network layer.

Icons are drawn at runtime: a rounded chip carrying the route short name, coloured per
agency from the Chicago Offline palette, cached as base64 PNG. Shipping a drawable per
transit mode would be dead weight and still would not tell you which route you are
looking at.

## Not decided yet

- CoT type. Markers currently use `a-n-G-E-V-C` for metadata only; with `nevercot` set
  the type never leaves the device, so this is cosmetic until someone argues otherwise.
- The 5 curated non-GTFS-RT feeds (CTA BusTime, PRT BusTime, OneBusAway, SIRI) are in
  the registry with `supported: false`. The pane says "adapter not implemented" rather
  than hiding them. Desktop adapters exist in `tools/`; they need porting to Java.
- **ATAK version gate.** This builds against SDK 5.8.0.10 and the APK declares
  `com.atakmap.app@5.8.0.CIV`. Eric's device loadout is ATAK 5.9.0, which will not load
  a 5.8-gated plugin. Building for 5.9 needs the 5.9 SDK from tak.gov, which needs his
  login. Targeting 5.8.0.10 is a deliberate current choice, not an oversight.
- Whether this is a takwerx market fit at all. It is an urban/domestic-support plugin,
  sibling to `traffic` and `cam-depot`, not to the wildland set.

## License

Code: see `LICENSE`. Feed metadata derives from the MobilityData catalog (CC0); each
agency's own feed carries its own license, recorded per row where the catalog supplies it.
