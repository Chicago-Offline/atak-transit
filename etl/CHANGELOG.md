# CHANGELOG

## v1.0.0

- Initial CloudTAK ETL for the atak-transit registry.
- Decodes GTFS-Realtime, CTA Train Tracker (`ttpositions`) and Amtraker feeds.
- Auth mode (`none` / `query_key` / `header_key` / `bearer`) is driven by the
  registry rather than hardcoded per agency.
