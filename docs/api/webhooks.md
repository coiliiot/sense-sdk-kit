# Webhooks

Instead of polling, we send each new event to your HTTPS URL as a `POST`,
signed with a secret only you and we know.

## Set up

```bash
curl -s -X PUT $API/webhook -H "Authorization: Bearer $KEY" -H "Content-Type: application/json" \
  -d '{"url": "https://your-server.example.com/coiliiot", "events": ["reading", "alarm", "offline", "leak"]}'
```
```json
{ "url": "https://your-server.example.com/coiliiot", "events": ["reading", "alarm", "offline", "leak"],
  "status": "active", "failing_since": null, "created_at": "…", "updated_at": "…",
  "secret": "whsec_…" }
```

- `secret` is shown **only when it is created** (the first `PUT`, or with
  `"rotate_secret": true`). Store it; we can't show it again.
- Leave out `events` to get everything. One URL per account; `PUT` again to
  change it (the secret stays).
- HTTPS and a public host name only.
- `POST /webhook/test` sends a `test` event now and tells you what your
  server answered. `GET /webhook` shows the setup, `DELETE /webhook` removes it.
- Changes reach our senders within about a minute.

## Each request

```http
POST /coiliiot HTTP/1.1
Content-Type: application/json
X-Coiliiot-Event: reading
X-Coiliiot-Delivery: dlv_9ec88b2f9d2a58f256964e53
X-Coiliiot-Signature: t=1795683950,v1=5f1c…

{"event":"reading","id":"dlv_9ec88b2f9d2a58f256964e53","time":"2026-11-26T08:45:50Z",
 "sensor_id":"C5590143313534303130","gateway_id":"A1B2C3D4E5F6",
 "data":{"temperature":21.32,"humidity":43.99,"battery":66.66,"rssi":-50}}
```

Answer any `2xx` within 3 seconds. Do slow work after answering. `id` is the
same on every retry of one event, so you can drop duplicates.

## Events

| `events` group | Event | When | Body fields |
|---|---|---|---|
| `reading` | `reading` | every new reading | `sensor_id`, `gateway_id`, `data` (same names and units as `/sensors`; leak sensors: `state`) |
| `alarm` | `alarm.triggered` | a value goes past an alarm limit | `alarm`: `event_id`, `property`, `limit` (`min`/`max`), `limit_value`, `value`, `peak`, `started_at` |
| `alarm` | `alarm.cleared` | back in range, or the limit was changed / removed | `alarm`: as above plus `ended_at`, `end_reason` (`recovered`, `limits_changed`, `alarm_removed`) |
| `offline` | `offline` / `online` | a gateway or sensor sent nothing for 10 minutes / is heard again (checked every 5 minutes) | `device` (`gateway`/`sensor`), `gateway_id`, `sensor_id`, `last_seen` |
| `leak` | `leak.detected` / `leak.cleared` | a leak sensor starts / stops detecting water | `leak`: `event_id`, `started_at`, `ended_at` |

Each limit crossing is its own alarm event (every crossing is sent, even when
the app's alarm email is limited to one a day). `event_id` matches
`GET /sensors/{id}/events`.

## Delivery and retries

- `reading`: best effort. One quick retry, then dropped. Nothing is lost on
  our side: fill gaps with
  `GET /sensors/{id}/readings?from=<time of the last reading you received>`
  (`raw` for gaps under 2 hours, `15min` beyond).
- Everything else: retried after 1 minute, 5 minutes, 30 minutes, then every
  hour, for up to 24 hours.
- After 24 hours of failures we **pause** the webhook (`status: "paused"`)
  and email the account. Fix your endpoint, then `PUT /webhook` again to
  resume.

## Check the signature

Compute HMAC-SHA256 of `t + "." + raw body` with your secret, compare it with
`v1` in constant time, and reject `t` older than 5 minutes. Use the **raw**
body bytes, before any JSON parsing.

### Python (Flask)

```python
import hashlib, hmac, os, time
from flask import Flask, request, abort

SECRET = os.environ["COILIIOT_WEBHOOK_SECRET"].encode()
app = Flask(__name__)

@app.post("/coiliiot")
def coiliiot():
    header = request.headers.get("X-Coiliiot-Signature", "")
    parts = dict(p.split("=", 1) for p in header.split(",") if "=" in p)
    t, v1 = parts.get("t", ""), parts.get("v1", "")
    body = request.get_data()  # raw bytes
    expected = hmac.new(SECRET, t.encode() + b"." + body, hashlib.sha256).hexdigest()
    if not t.isdigit() or abs(time.time() - int(t)) > 300 or not hmac.compare_digest(expected, v1):
        abort(400)
    event = request.get_json()
    # … queue it for your own processing …
    return "", 204
```

### Node (Express)

```js
import crypto from "node:crypto";
import express from "express";

const SECRET = process.env.COILIIOT_WEBHOOK_SECRET;
const app = express();

app.post("/coiliiot", express.raw({ type: "application/json" }), (req, res) => {
  const parts = Object.fromEntries((req.get("X-Coiliiot-Signature") || "").split(",").map((p) => p.split("=")));
  const t = Number(parts.t);
  const expected = crypto.createHmac("sha256", SECRET).update(`${parts.t}.${req.body}`).digest();
  const got = Buffer.from(parts.v1 || "", "hex");
  if (!t || Math.abs(Date.now() / 1000 - t) > 300 || got.length !== expected.length || !crypto.timingSafeEqual(got, expected)) {
    return res.sendStatus(400);
  }
  const event = JSON.parse(req.body);
  // … queue it for your own processing …
  res.sendStatus(204);
});

app.listen(3000);
```
