# Network & Privacy Disclosure — ATAK Transit plugin

Prepared for the TAK Product Center third-party plugin review.
Applies to: `atak-transit` v0.1.3, built against the ATAK-CIV 5.8.0 SDK.
Repository: https://github.com/Chicago-Offline/atak-transit

---

## 1. Summary

ATAK Transit draws public transit vehicles and route geometry on the ATAK map.
It is a read-only consumer of publicly published transit feeds.

The plugin **declares no Android permissions of its own**, **collects nothing**,
**emits no CoT**, and **contains no analytics, telemetry, or crash-reporting SDK**.

---

## 2. Android permissions

`plugin/app/src/main/AndroidManifest.xml` declares **zero `uses-permission`
elements**. The plugin runs inside the ATAK process and uses only the network
access ATAK already holds.

It does **not** request or use location, camera, microphone, contacts, SMS,
storage, or any identifier permission.

## 3. Data the plugin collects or transmits

**None.**

Specifically, the plugin does not read, log, or transmit:

- the operator's position or self-marker (no `getSelfMarker`, no `LocationManager`,
  no `ACCESS_FINE_LOCATION`)
- the device callsign, UID, or team (no `getDeviceCallsign`, no `getUid()`)
- any device or advertising identifier
- map viewport, usage, or interaction data

There is no first-party backend. Chicago Offline operates no server that this
plugin reports to, and receives no data from installs.

Outbound requests are `GET`s for feed data. Depending on the agency, they may
include a public feed identifier or an operator-supplied API key. The plugin also
sends a static User-Agent:

```
ATAK-Transit/0.1 (+https://github.com/Chicago-Offline/atak-transit)
```

Transit operators therefore see an ordinary feed client. They do not learn who or
where the user is beyond the usual source-IP exposure of any HTTPS request.

## 4. CoT behavior — zero load on the TAK Server

Every map object the plugin creates is tagged `nevercot`:

- `TransitLayer.java:120` — `m.setMetaBoolean("nevercot", true)` on every vehicle marker
- `ShapeLayer.java:119` — `p.setMetaBoolean("nevercot", true)` on every route polyline

ATAK will not serialize or transmit these objects. Transit markers stay local to
the device and **never reach the TAK Server, the data package sync, or other
clients**. A 1,300-vehicle feed at a 30-second refresh produces **0** outbound CoT
events.

This is deliberate: transit vehicles are high-churn ephemeral clutter and have no
business on a shared operational picture.

## 5. Endpoints contacted

### 5.1 Transit agency feeds

The plugin ships a registry of **121 agencies across 44 metros**
(`assets/transit-registry.json`), spanning **70 distinct upstream hosts**. These
were selected from 128 probed candidates. A feed is contacted **only when the
operator explicitly enables that agency** — a fresh install with no agencies
enabled makes no network requests at all.

Last-probe status of the 121 shipped agencies:

| Status | Count | Meaning |
|---|---|---|
| `needs_key` | 56 | Requires an operator-supplied API key |
| `open` | 57 | No personal key required |
| `unreachable` | 7 | Did not respond at probe time; shipped anyway |
| `empty` | 1 | Responded with no vehicles at probe time |

Representative hosts (full list in the registry asset):

| Host | Agencies served |
|---|---|
| `api.goswift.ly` | 25 |
| `exo.quebec` / `opendata.exo.quebec` | 12 / 3 |
| `exo.chrono-saeiv.com` | 9 |
| `passio3.com` | 5 |
| `api.511.org` | 4 |
| `api.pugetsound.onebusaway.org` | 4 |
| `api-v3.amtraker.com` (Amtrak) | 3 |
| `truetime.portauthority.org` | 3 |
| `bct.tmix.se` | 3 |
| `www.ctabustracker.com`, `lapi.transitchicago.com` (CTA) | 2 |
| `bustime.mta.info`, `api-endpoint.mta.info` (MTA) | 2 |
| `api.wmata.com`, `api.stm.info`, `api.octa.net`, `svc.metrotransit.org`, … | 1 each |

The open feeds include Amtrak, Via Rail Canada, and the international sources.
Bordeaux's URL includes a publicly published open-data identifier. Some other
agencies require an operator-supplied developer key; CTA Bus and Metra are in
this group. An `open` probe verdict does not necessarily mean a key is never
needed: a non-GTFS adapter can be probed using a public test key.

### 5.2 Route geometry

```
https://raw.githubusercontent.com/Chicago-Offline/atak-transit/main/shapes/
```

`ShapeStore.java:40`. Static route-shape GeoJSON is fetched on demand from the
public repository when the operator turns on route lines. Served by GitHub; no
account, token, or query string. Hosted there rather than bundled so a reroute
can be corrected without a plugin release.

### 5.3 Registry refresh (optional)

The agency registry defaults to the bundled asset. An operator may point
`transit.registry_url` at a different URL — for example a registry hosted inside
their own enclave. The plugin contacts no remote registry unless that preference
is set.

### 5.4 Notes for review

- Every endpoint the plugin contacts is addressed by hostname. The registry
  previously carried one agency published only as a bare IPv4 host; that entry
  was removed in v0.1.3.
- Feed URLs use `https://` wherever the agency's own server supports it. As of
  v0.1.3 that is every endpoint in the registry except three agencies —
  `realtime.cota.com` (COTA, Columbus), `transitdata.calgary.ca` (Calgary
  Transit) and `transitdata.nashvillemta.org` (WeGo, Nashville) — which publish
  over cleartext `http://` only and do not answer on 443. These are agency-side
  limitations the plugin cannot fix. None of the three requires a key, so no
  credential is ever sent over cleartext.
- A transit feed is public data: it is the same answer the agency returns to
  anyone who asks. The cleartext exposure is that a network observer could see
  *which* agency is being polled, not who is asking or where they are.

## 6. Credential storage

Agencies that require a key store it in ATAK's default `SharedPreferences` under
`transit.key.<agencyId>`, entered by the operator. Keys are held in plaintext in
app-private preferences — the same posture as other ATAK plugin settings — and are
sent **only** to that agency's own endpoint, as a query parameter, a raw auth
header, or an RFC 6750 bearer token, per that agency's published scheme
(`FeedClient.java:47-56`). Keys are never transmitted anywhere else and never
leave the device by any other path.

These are free public developer keys for open transit data. They are not
credentials of operational consequence.

## 7. Resource behavior

| Control | Default | Range |
|---|---|---|
| Refresh interval | 30 s | 10–600 s |
| Stale prune | 180 s | 30–3600 s |
| Max vehicles per agency | 600 | operator-set |
| Icon stale/dim threshold | 120 s | fixed |
| Connect / read timeout | 8 s / 15 s | fixed |
| Max response size | 8 MB | fixed |

Vehicles not updated within the stale window are removed. A viewport-only mode
and per-agency mode filters (bus / rail / ferry) further bound marker count.
A typical large feed is ~250 KB per refresh.

## 8. Third-party code

No analytics, advertising, crash-reporting, or tracking libraries are present.
A repository-wide search for `analytics`, `telemetry`, `crashlytics`,
`firebase`, `amplitude`, `sentry`, and `mixpanel` returns no matches.

The plugin is 18 Java source files with a hand-written minimal protobuf reader
(`Pb.java`) for GTFS-Realtime, specifically to avoid pulling in a protobuf runtime.

## 9. Contact

Eric Muehlstein — Chicago Offline — https://github.com/Chicago-Offline/atak-transit
