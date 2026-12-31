# sense-sdk-kit

Everything an OEM partner needs to build on the Coiliiot Sense platform:
BLE gateway provisioning, gateway/sensor registration, and reading sensor
data, backed by Coiliiot's staging sandbox (`coiliiot-sense-staging`), not
production.

This repo ships **compiled** SDKs and full documentation, not source —
see each platform's own README for install/usage details and its own
demo app to copy from freely.

## Getting started: test with your own gateway

This guide moves one of your RG-RW10 gateways to our **staging** server, so
you can try the SDKs and the server API with real devices. It takes about
15 minutes. You can move the gateway back to production whenever you like
(see "Going back to production" at the end of the steps).

<details>
<summary><b>Show the steps</b> (5 steps, with GIFs)</summary>

You need:

- an RG-RW10 gateway (with at least one sensor) that is already set up in the
  Coiliiot Sense app;
- your phone, with Bluetooth on, near the gateway;
- the Wi-Fi name and password the gateway uses.

> **Staging is for testing only.** It has no uptime guarantee and its data may
> be reset. Don't rely on a gateway on staging for anything important.

### Step 1. Send us your app account

Reply to our email with the **email address you sign in to the Coiliiot Sense
app with**. If you sign in with Google rather than an email and password,
tell us that too: the SDK demo apps sign in with an email and password.

We turn on business and staging access for that account and email you your
**API key** (it starts with `csk_test_`). Keep the key private: anyone who has
it can read and change your devices.

### Step 2. Update the app and check your access

1. Update **Coiliiot Sense** to the latest version from the App Store or
   Google Play.
2. Close the app fully (swipe it away) and open it again. The app checks your
   account type only when it starts.
3. Open the **Settings** tab and go to **Account Settings**. You should see
   **Account type: Business** and **Staging access: Enabled**.

<img src="docs/getting-started/02-settings-access.png" alt="Settings showing Account type Business and Staging access Enabled" width="300">

Still showing *Standard*? Sign out and sign in again. If it still says
*Standard*, reply to our email.

### Step 3. Update the gateway firmware to 1.0.4 or later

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

### Step 4. Move the gateway to staging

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

### Step 5. Check that it works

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
| Add the SDK to your own app | [Two parts](#two-parts-bluetooth-and-cloud), then your platform: [React Native](#react-native), [Android](#android) or [iOS](#ios) |

### Going back to production

Repeat [Step 4](#step-4-move-the-gateway-to-staging), but choose **Server:
Production**. The gateway goes back to your normal account, with its history
from before the switch. Data recorded while it was on staging stays on
staging.

### Trouble?

| What you see | What to do |
|---|---|
| No **Server** row on the setup screen | Your account isn't business yet: check [Step 2](#step-2-update-the-app-and-check-your-access) |
| "Update firmware first" | The gateway is older than 1.0.4: do [Step 3](#step-3-update-the-gateway-firmware-to-104-or-later) |
| "This account cannot switch this gateway to staging" | The gateway belongs to a different app account. Sign in with the account that owns it |
| The gateway doesn't show up in **Add Gateway** | Make sure the LED is flashing slowly (hold Reset for 5 s again) and your phone is close to it |
| API answers `401` | Check the key: copy it again from our email, with no spaces |

For anything else, reply to our email and include your gateway ID (on the
gateway's label and in the app).

</details>

## Two parts: Bluetooth and Cloud

The SDK comes in two parts that don't depend on each other:

| Part | What it does | Needs |
|---|---|---|
| **Bluetooth** | Find a gateway nearby, connect, send it WiFi details, start a firmware update | Nothing from Coiliiot: no account, no Firebase |
| **Cloud** | Sign in, add gateways and sensors to an account, latest readings | A staging account (see [Getting started](#getting-started-test-with-your-own-gateway)) |

| Your gateways… | Use |
|---|---|
| talk to Coiliiot's cloud | both parts |
| run custom firmware that talks to **your own** cloud | the Bluetooth part only |

The demo apps use both parts and start with sign-in, because the demo
gateways run Coiliiot's staging firmware, which needs the signed-in
account's ID when it gets its WiFi details. That's a need of the demo, not
of the Bluetooth part: with custom firmware and your own cloud, use the
Bluetooth part alone, with no Coiliiot account.

## Server API

For your server, dashboard or ERP: read live values and history, change
settings, add and remove devices, start firmware updates, export CSV and get
readings and alarms pushed to your URL. Uses an API key (`csk_test_…`) that
we send with your staging account.

- [`docs/api/README.md`](docs/api/README.md): quickstart (curl, Python, Node)
- [`docs/api/openapi.yaml`](docs/api/openapi.yaml): full reference
- [`docs/api/webhooks.md`](docs/api/webhooks.md): push delivery and signature check
- [`docs/api/limits.md`](docs/api/limits.md): retention, freshness, rate limits, firewall list

## React Native

<img src="docs/demo.gif" alt="RN demo app: sign in, scan, provision, register, claim sensors" width="320">

- **[`react-native/sdk-ble/`](react-native/sdk-ble)** — the Bluetooth
  part, `@coiliiot/sense-ble` (`coiliiot-sense-ble-0.4.0.tgz`), and its
  [README](react-native/sdk-ble/README.md). No Firebase packages needed.
- **[`react-native/sdk-cloud/`](react-native/sdk-cloud)** — the Cloud
  part, `@coiliiot/sense-cloud` (`coiliiot-sense-cloud-0.4.0.tgz`), and its
  [README](react-native/sdk-cloud/README.md). No TypeScript source.
- **[`react-native/demo/`](react-native/demo)** — a complete,
  buildable reference app. See
  [`react-native/demo/README.md`](react-native/demo/README.md) for
  setup, the test account, and troubleshooting.

## Android

- **[`android/sdk-ble/`](android/sdk-ble)** — the Bluetooth part's
  `.aar` and its [README](android/sdk-ble/README.md). No Firebase.
- **[`android/sdk-cloud/`](android/sdk-cloud)** — the Cloud part's
  `.aar` and its [README](android/sdk-cloud/README.md). No Kotlin
  source.
- **[`android/demo/`](android/demo)** — a complete, buildable native
  Kotlin/Compose reference app exercising the same flow as the RN
  demo, and verified end to end on real hardware. See
  [`android/demo/README.md`](android/demo/README.md) for setup, the test
  account, and what that real-device pass found.

This is for OEM partners building a native (or Kotlin Multiplatform)
Android app instead of React Native — a native Android library plugs
into a KMP app directly, with no bridge needed.

## iOS

- **[`ios/sdk-ble/`](ios/sdk-ble)** — the Bluetooth part,
  `CoiliiotSenseBLE.xcframework`, and its
  [README](ios/sdk-ble/README.md). No Firebase inside.
- **[`ios/sdk-cloud/`](ios/sdk-cloud)** — the Cloud part,
  `CoiliiotSenseCloud.xcframework`, and its
  [README](ios/sdk-cloud/README.md). No Swift source, and no peer
  dependencies to add — unlike Android/React Native, Firebase is
  compiled directly into the framework.
- **[`ios/demo/`](ios/demo)** — a complete, buildable native SwiftUI
  reference app exercising the same flow as the other two demos, and
  verified end to end on real hardware. See
  [`ios/demo/README.md`](ios/demo/README.md) for setup, the test account,
  and what that real-device pass found.

This is for OEM partners building a native iOS app instead of React
Native. Read [`ios/sdk-cloud/README.md`](ios/sdk-cloud/README.md)'s note
on Firebase before integrating the Cloud part if your own app also uses
Firebase for anything else.

## Distribution

Every platform ships from a [GitHub Release](../../releases) with its
compiled artifact attached (the iOS one as a zipped `.xcframework`), so
you don't need repo tree access to grab a copy — see each platform's own
README for the exact install command.

Release tags (e.g. `v0.4.0`) version the kit as a whole, and every file
in a release carries the same number: the `v0.4.0` release ships
`coiliiot-sense-ble-0.4.0.tgz`, `coiliiot-sense-cloud-0.4.0.tgz`,
`coiliiot-sense-ble-0.4.0.aar`, `coiliiot-sense-cloud-0.4.0.aar`,
`CoiliiotSenseBLE-0.4.0.xcframework.zip` and
`CoiliiotSenseCloud-0.4.0.xcframework.zip`.
