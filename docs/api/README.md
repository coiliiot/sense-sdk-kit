# Coiliiot Sense API (v1)

Read your gateways and sensors, change their settings, add and remove devices,
start firmware updates, export history, and get new readings and alarms
pushed to your server, all from your own system.

This is the **staging** API, for testing with your own kit before you buy. It
only ever sees the devices of the account the key belongs to.

| | |
|---|---|
| Base URL | `https://us-central1-coiliiot-sense-staging.cloudfunctions.net/api/v1` |
| Auth | `Authorization: Bearer <your API key>` (`csk_test_…`, from our email) |
| Format | JSON over HTTPS. Server to server only (no CORS) |
| Time | Responses in ISO 8601 UTC. `from` / `to` accept ISO 8601 or Unix milliseconds |
| Units | Always metric: °C, %RH, battery %, RSSI dBm. Values include the calibration offsets you set |

- Full reference: [`openapi.yaml`](openapi.yaml)
- Limits, data retention and freshness: [`limits.md`](limits.md)
- Push delivery: [`webhooks.md`](webhooks.md)

## Quickstart

Keep the key on your server. Anyone with it can read and change your devices.

```bash
export KEY=csk_test_xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
export API=https://us-central1-coiliiot-sense-staging.cloudfunctions.net/api/v1
```

**1. Check the key**

```bash
curl -s $API/me -H "Authorization: Bearer $KEY"
```
```json
{ "account": { "email": "it@example.com", "type": "business", "environment": "staging" },
  "key": { "key_id": "csk_test_a1b2c3d4", "created_at": "2026-11-26T08:00:00Z" },
  "counts": { "gateways": 1, "sensors": 2 } }
```

**2. Latest values of every sensor**

```bash
curl -s $API/sensors -H "Authorization: Bearer $KEY"
```
```json
{ "data": [ {
  "sensor_id": "C5590143313534303130", "gateway_id": "A1B2C3D4E5F6",
  "name": "Freezer A", "model": "Sense-RS-TH10", "type": "climate", "tags": ["Freezers"],
  "online": true, "last_seen": "2026-11-26T08:17:55Z", "battery": 92, "rssi": -71,
  "latest": { "time": "2026-11-26T08:17:55Z", "temperature": -18.4, "humidity": 41.2 },
  "alarm": { "temperature": { "min": -25, "max": -15 } },
  "calibration": { "temperature": -0.5 }
} ] }
```

**3. The last 24 hours, hourly**

```bash
curl -s "$API/sensors/C5590143313534303130/readings?resolution=hourly" -H "Authorization: Bearer $KEY"
```
```json
{ "sensor_id": "C5590143313534303130", "resolution": "hourly",
  "from": "2026-11-25T08:00:00Z", "to": "2026-11-26T08:00:00Z",
  "units": { "temperature": "°C", "humidity": "%" },
  "data": [ { "time": "2026-11-25T08:00:00Z", "count": 40,
              "temperature": { "avg": -18.3, "min": -18.9, "max": -17.8 },
              "humidity": { "avg": 41.0, "min": 40.2, "max": 42.1 } } ],
  "next_cursor": null }
```
Leave out `resolution` and the API picks the most detailed one that fits the
range in one page (≤ 1000 points). When `next_cursor` isn't `null`, call again
with `&cursor=<next_cursor>`.

**4. Set an alarm limit**

```bash
curl -s -X PUT $API/sensors/C5590143313534303130/alarm \
  -H "Authorization: Bearer $KEY" -H "Content-Type: application/json" \
  -d '{"temperature": {"min": -25, "max": -15}}'
```
Properties you leave out stay as they are; `null` turns that alarm off. The
Coiliiot app shows the change right away, and alarm push and email work as
before.

**5. Add a sensor**

Press the sensor's button so the gateway hears it, then:

```bash
curl -s $API/gateways/A1B2C3D4E5F6/unregistered-sensors -H "Authorization: Bearer $KEY"
curl -s -X POST $API/sensors -H "Authorization: Bearer $KEY" -H "Content-Type: application/json" \
  -d '{"sensor_id": "9F4A0F43313539373330", "gateway_id": "A1B2C3D4E5F6"}'
```

### Python

```python
import os, requests

API = "https://us-central1-coiliiot-sense-staging.cloudfunctions.net/api/v1"
s = requests.Session()
s.headers["Authorization"] = f"Bearer {os.environ['KEY']}"

for sensor in s.get(f"{API}/sensors", timeout=10).json()["data"]:
    print(sensor["name"], sensor["latest"])

r = s.get(f"{API}/sensors/{sensor['sensor_id']}/readings", params={"resolution": "hourly"}, timeout=10)
r.raise_for_status()
for point in r.json()["data"]:
    print(point["time"], point["temperature"]["avg"])
```

### Node (18+)

```js
const API = "https://us-central1-coiliiot-sense-staging.cloudfunctions.net/api/v1";
const headers = { Authorization: `Bearer ${process.env.KEY}`, "Content-Type": "application/json" };

const { data } = await (await fetch(`${API}/sensors`, { headers })).json();
for (const s of data) console.log(s.name, s.latest);

await fetch(`${API}/sensors/${data[0].sensor_id}/alarm`, {
  method: "PUT", headers, body: JSON.stringify({ temperature: { min: -25, max: -15 } }),
});
```

## Endpoints

| | Endpoint | What it does |
|---|---|---|
| 1 | `GET /me` | Account, key and device counts |
| 2 | `GET /gateways` | All gateways with their sensors |
| 3 | `GET /gateways/{gateway_id}` | One gateway |
| 4 | `GET /sensors` | All sensors with latest values (`?gateway_id=` to filter) |
| 5 | `GET /sensors/{sensor_id}` | One sensor |
| 6 | `GET /sensors/{sensor_id}/readings` | History: `from`, `to`, `resolution`, `cursor`, `limit` |
| 7 | `GET /sensors/{sensor_id}/events` | Alarm history (climate) or leaks (leak sensors) |
| 8 | `PUT` / `GET` / `DELETE /webhook`, `POST /webhook/test` | Push delivery, see [webhooks.md](webhooks.md) |
| 9 | `PATCH /gateways/{gateway_id}` | `{"name"}` |
| 10 | `PATCH /sensors/{sensor_id}` | `{"name", "tags"}` (tags are labels; new labels are created) |
| 11 | `GET` / `PUT /sensors/{sensor_id}/alarm` | Alarm limits per property |
| 12 | `PUT /sensors/{sensor_id}/calibration` | Offsets, e.g. `{"temperature": -0.5}`; `0` or `null` removes |
| 13 | `POST /gateways` | `{"gateway_id"}`: add a gateway after its Bluetooth setup |
| 14 | `DELETE /gateways/{gateway_id}` | Remove a gateway and its sensors from the account |
| 15 | `GET /gateways/{gateway_id}/unregistered-sensors` | Sensors heard in the last 5 minutes, not added yet |
| 16 | `POST /sensors` | `{"sensor_id", "gateway_id"}`: add a sensor |
| 17 | `DELETE /sensors/{sensor_id}` | Remove a sensor |
| 18 | `GET /firmware?model=Sense-RG-RW10` | Published firmware versions, newest first |
| 19 | `POST /gateways/{gateway_id}/firmware-update` | `{"version"}`: start an update; `update_pending` shows until the gateway restarts |
| 20 | `GET /sensors/{sensor_id}/export` | CSV file: `from`, `to`, `resolution` |

Not in the API: other accounts' devices, firmware from your own URL (only
versions we publish), and the first Bluetooth setup of a gateway (use the
Coiliiot app or our SDK; the gateway isn't online yet).

## Errors

```json
{ "error": { "code": "sensor_not_found", "message": "Sensor 123 not found." } }
```

| Status | When |
|---|---|
| 400 | Bad parameter or value (`invalid_parameter`, `invalid_value`, `invalid_body`, `resolution_out_of_range`, `unknown_version`, …) |
| 401 | Missing, invalid or turned-off key (`missing_key`, `invalid_key`, `revoked_key`) |
| 404 | Not found **or not yours**: we never say whether someone else's device exists |
| 405 | Wrong method for that path |
| 409 | `already_owned` (another account's gateway or sensor), `update_pending`, `already_installed` |
| 429 | More than 60 requests a minute; wait `Retry-After` seconds |
| 500 | Our fault; try again |

Every change made with your key is logged with the key ID and the values
before and after.

## Versioning

`/v1` is in the path. Within v1, fields are only ever added, never renamed or
removed, so ignore fields you don't know.
