# atak-transit CloudTAK ETL

A [CloudTAK](https://github.com/dfpc-coe/CloudTAK) ETL task that publishes realtime
transit vehicle positions onto a TAK map.

It is driven by the same registry the ATAK plugin uses — `registry/runtime.json` in
this repo — so an agency that works in the plugin works here, with the same feed URL,
the same auth style, and the same decoder field mappings.

## What it does

Each run:

1. Loads the runtime registry over HTTP (this repo's `main` by default).
2. Selects the agencies you listed in `AGENCIES`.
3. Fetches each agency's vehicle-position feed.
4. Decodes it — GTFS-Realtime protobuf, CTA Train Tracker JSON, or Amtraker JSON.
5. Submits one GeoJSON point Feature per vehicle to CloudTAK.

Vehicle UIDs are stable (`transit.<agency>.<vehicle>`), so repeated polls move the
existing marker instead of littering the map with duplicates.

## Protocols

| `protocol` | Source | Notes |
|---|---|---|
| `gtfs-rt` | GTFS-Realtime `FeedMessage` protobuf | Decoded on the wire, no protobuf runtime |
| `ttpositions` | CTA Train Tracker `ttpositions.aspx` | Chicago 'L' trains, requires a key |
| `amtraker` | Amtraker v3 API | Amtrak, VIA Rail, Brightline |

## Configuration

| Field | Description |
|---|---|
| `AGENCIES` | Rows of `{ AgencyId, ApiKey }`. `AgencyId` must match an `id` in the registry. |
| `REGISTRY_URL` | Override the registry source. Defaults to `registry/runtime.json` on this repo's `main`. |
| `SubmitEmpty` | Submit an empty FeatureCollection when every feed fails (clears stale markers). Off by default. |
| `DEBUG` | Log per-agency decode counts. |

### API keys

This repository is public and **contains no keys**. Agencies whose registry `auth`
is not `none` need a key supplied per-agency in the CloudTAK UI, which stores it as
a task secret. The registry's `auth` field decides how it is sent:

- `query` — appended as `?<authParam|key>=<ApiKey>`
- `header` — sent as `<authParam|Authorization>: <ApiKey>`
- `bearer` — sent as `Authorization: Bearer <ApiKey>`

## Output

Features carry `metadata` matching the `OutputSchema` in `task.ts`: agency, route,
trip, stop, vehicle label, bearing, speed (m/s), occupancy, and the feed-reported
timestamp. CoT type is `a-n-G-E-V-C` (ground equipment, civilian vehicle).

## Development

```sh
npm install
npm run lint
npm run build
```

Run it locally against a live feed — `local()` reads the task env from a local file
the same way every CloudTAK ETL does:

```sh
npx tsx task.ts
```
