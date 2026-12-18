# Getting started: test the SDK and API with your own gateway

This guide moves one of your RG-RW10 gateways to our **staging** server, so
you can try the SDKs and the server API with real devices. It takes about
15 minutes. You can move the gateway back to production whenever you like
(see [Going back to production](#going-back-to-production)).

You need:

- an RG-RW10 gateway (with at least one sensor) that is already set up in the
  Coiliiot Sense app;
- your phone, with Bluetooth on, near the gateway;
- the Wi-Fi name and password the gateway uses.

> **Staging is for testing only.** It has no uptime guarantee and its data may
> be reset. Don't rely on a gateway on staging for anything important.

---

## Step 1. Send us your app account

Reply to our email with the **email address you sign in to the Coiliiot Sense
app with**. If you sign in with Google rather than an email and password,
tell us that too: the SDK demo apps sign in with an email and password.

We turn on business and staging access for that account and email you your
**API key** (it starts with `csk_test_`). Keep the key private: anyone who has
it can read and change your devices.

## Step 2. Update the app and check your access

1. Update **Coiliiot Sense** to the latest version from the App Store or
   Google Play.
2. Close the app fully (swipe it away) and open it again. The app checks your
   account type only when it starts.
3. Open the **Settings** tab and go to **Account Settings**. You should see
   **Account type: Business** and **Staging access: Enabled**.

<img src="docs/getting-started/02-settings-access.png" alt="Settings showing Account type Business and Staging access Enabled" width="300">

Still showing *Standard*? Sign out and sign in again. If it still says
*Standard*, reply to our email.

## Step 3. Update the gateway firmware to 1.0.4 or later

1. On the **Devices** screen, tap your gateway, then tap **Gateway
   Firmware**. The list marks the installed version **(current)**. If it
   says **v1.0.4 (current)** or later, skip to Step 4.
2. Otherwise tap **v1.0.4** (or a later version) in the list, tap
   **Update**, then tap **Update** again to confirm. Pick the version from
   the list; don't use the default update arrow next to the version.
3. The gateway's LED flashes quickly while it updates. Keep it plugged in.
   This takes a few minutes. When the LED stays on without flashing, the
   update is done and the app shows **1.0.4**.

<img src="docs/getting-started/03-update-firmware.gif" alt="Opening Gateway Firmware, choosing v1.0.4, confirming, and the gateway showing 1.0.4 when the update is done" width="300">

*The few minutes of updating are skipped.*

If the LED never starts flashing, unplug the gateway, plug it back in, wait
until the LED stays on, and try again.

## Step 4. Move the gateway to staging

1. Press and hold the gateway's **Reset** button for **5 seconds**. The
   Internet LED starts flashing slowly: the gateway is waiting for setup.
2. In the app, tap **ADD GATEWAY**, tap the search icon to scan, tap your
   gateway (**Coiliiot RW10** with its ID) and tap again to connect.
3. On **Setting Gateway**, check the Wi-Fi name (**SSID**) and tap
   **Password** to enter your Wi-Fi password.
4. Tap **Server**, choose **Staging** and tap **Save**. The screen says
   *This gateway will connect to "Staging"*.
5. Tap **Confirm Settings**. The app sends the Wi-Fi details, the gateway
   joins your Wi-Fi, then connects to the staging server. The last step can
   take 20–30 seconds.
6. When **Gateway Connected** appears, tap **OK**. Back on **Devices**, your
   gateway now shows **Running on staging**. That means it worked.

<img src="docs/getting-started/04-move-to-staging.gif" alt="Adding the gateway again, choosing Server: Staging, and the gateway showing Running on staging" width="300">

*The wait for the cloud server is shown at 5× speed. The Wi-Fi name and
password are blurred.*

Your sensors move with the gateway, with their names, alarm limits and
calibration; you don't need to add them again. Sensor
history on staging starts from the moment you switch.

## Step 5. Check that it works

Call the API with your key:

```bash
export KEY=csk_test_xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx
export API=https://us-central1-coiliiot-sense-staging.cloudfunctions.net/api/v1

curl -s $API/me -H "Authorization: Bearer $KEY"
```

You should see your email, `"environment": "staging"`, and your gateway in the
counts:

```json
{ "account": { "email": "you@example.com", "type": "business", "environment": "staging" },
  "key": { "key_id": "csk_test_a1b2c3d4", "created_at": "2026-12-18T08:00:00Z" },
  "counts": { "gateways": 1, "sensors": 2 } }
```

If `gateways` is `0`, wait a minute and try again. Sensors send new values
about every 1.5 minutes; pressing a sensor's button makes it send at once.

**You're ready.** From here:

| To… | Read |
|---|---|
| Use the server API (readings, alarms, webhooks, CSV export) | [`docs/api/README.md`](docs/api/README.md) |
| Try a demo app on your phone | the demo README for [React Native](react-native/demo/README.md), [Android](android/demo/README.md) or [iOS](ios/demo/README.md). Sign in with the same email and password as the Coiliiot app |
| Add the SDK to your own app | the [main README](README.md) |

---

## Going back to production

Repeat [Step 4](#step-4-move-the-gateway-to-staging), but choose **Server:
Production**. The gateway goes back to your normal account, with its history
from before the switch. Data recorded while it was on staging stays on
staging.

## Trouble?

| What you see | What to do |
|---|---|
| No **Server** row on the setup screen | Your account isn't business yet: check [Step 2](#step-2-update-the-app-and-check-your-access) |
| "Update firmware first" | The gateway is older than 1.0.4: do [Step 3](#step-3-update-the-gateway-firmware-to-104-or-later) |
| "This account cannot switch this gateway to staging" | The gateway belongs to a different app account. Sign in with the account that owns it |
| The gateway doesn't show up in **Add Gateway** | Make sure the LED is flashing slowly (hold Reset for 5 s again) and your phone is close to it |
| API answers `401` | Check the key: copy it again from our email, with no spaces |

For anything else, reply to our email and include your gateway ID (on the
gateway's label and in the app).
