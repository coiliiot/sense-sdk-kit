# Limits, data retention and freshness

## How long history is kept

| `resolution` | Kept for | Each point is |
|---|---|---|
| `raw` | last 2 hours | one reading (about every 1.5 minutes per sensor) |
| `15min` | 14 days | average, min and max of the readings in 15 minutes |
| `hourly` | about 2 months | the same, per hour |
| `4hour` | about 6 months | the same, per 4 hours |
| `12hour` | long-term | the same, per 12 hours |
| `daily` | long-term | the same, per day |

Asking for a resolution older than it is kept returns
`400 resolution_out_of_range` with `oldest_available`. Leave `resolution` out
and the API picks the most detailed one that holds your `from` and fits one
page (1000 points).

Recommended pattern: poll `GET /sensors` for live values; use
`/readings` for charts and reports; store what you need longer than the
table above on your side.

## How fresh the data is

- `GET /sensors` `latest` and `raw` readings: live, as fresh as the Coiliiot
  app (a sensor sends about every 1.5 minutes).
- Summaries (`15min`, `hourly`, …): appear after each scheduled run (every
  15 minutes, every hour, …) and can be up to about 15 minutes behind.
- `online`: `false` when a gateway or sensor has sent nothing for 10 minutes.

## Rate limit

60 requests per minute per key. Over it, you get `429 rate_limited` with a
`Retry-After` header (seconds). That is enough to poll every few seconds;
use webhooks instead of fast polling.

## Pages and files

- `readings` and `events`: at most 1000 items per page; follow `next_cursor`.
- `export`: CSV, at most 20,000 rows per file (pick a coarser resolution or a
  shorter range for more).

## Values

- Metric only: °C, %RH (`humidity`), soil moisture %, EC µS/cm, battery %,
  RSSI dBm.
- Values include the calibration offsets set in the app or with
  `PUT /sensors/{id}/calibration` (ranges: ±20 for temperature and
  humidity, ±2000 for EC).
- Alarm limits must be inside the sensor's measuring range
  (`TH`: temperature −40…80 °C, humidity 0…100 %), with `min` below `max`.

## Staging terms

- For testing only. No uptime guarantee.
- Test data may be reset. History starts when your gateway moves to staging.
- One active API key per account. A new key turns the old one off at once.

## Network allowlist

If your servers or gateways sit behind a firewall, allow outgoing HTTPS (443) to:

- `us-central1-coiliiot-sense-staging.cloudfunctions.net` (API and gateway sign-in)
- `coiliiot-sense-staging-default-rtdb.firebaseio.com` (gateway data)
- `coiliiot-sense.web.app` (firmware downloads)

Webhooks come from Google Cloud addresses (no fixed IP); check the signature
instead of the address (see [webhooks.md](webhooks.md)).
