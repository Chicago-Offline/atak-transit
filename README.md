# atak-transit

Live public-transit vehicles as ATAK map items, fed by an evidence-backed agency registry.

**Status: pre-alpha. Registry pipeline works; no plugin code yet.** Nothing has been
offered upstream to takwerx and nothing should be until the registry stops moving.

## Why a registry instead of a Chicago tracker

This started as "put CTA buses on the map." It should not be built that way. Realtime
transit is a *protocol* problem, not a city problem — GTFS-Realtime is one wire format
that several hundred North American agencies already publish. The city-specific part is
a URL and sometimes a key, which belongs in data, not in code.

So the deliverable is split:

- `registry/agencies.json` — every agency we know of in a target metro, its feed URLs,
  its auth mode, its bounding box, and **a probe result proving whether that feed
  answered**. Regenerable from scratch.
- the plugin (not yet written) — one GTFS-RT engine, plus adapters for the handful of
  agencies that predate the standard, consuming the registry at runtime.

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

See `docs/PROBE-REPORT.md` (generated). At last run: **119 agencies across 35 metros —
47 open with no credential, 58 credentialed, 5 empty, 6 unreachable from this host,
3 genuinely dead.**

Largest open feeds: TTC Toronto (1,296 vehicles), Valley Metro Phoenix (530),
King County Metro (366), MBTA (328), Metro Transit MSP (326), RTD Denver (316),
Capital Metro Austin (275), Greater Cleveland RTA (232).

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

## Not decided yet

- CoT type for a transit vehicle, and whether vehicles are ever allowed off-device.
  Current assumption: **local map items only**, dedicated group, staleness expiry. A
  1,300-vehicle feed at 30s must never reach Data Sync.
- Protobuf on Android: the registry build avoids a protobuf dep, the plugin cannot.
  Needs a size/proguard check against the plugin pipeline's release rules.
- Key storage per agency in Tool Preferences; nothing baked into the APK.
- Whether this is a takwerx market fit at all. It is an urban/domestic-support plugin,
  sibling to `traffic` and `cam-depot`, not to the wildland set.

## License

Code: see `LICENSE`. Feed metadata derives from the MobilityData catalog (CC0); each
agency's own feed carries its own license, recorded per row where the catalog supplies it.
