# sense-sdk-kit

Everything an OEM partner needs to build on the Coiliiot Sense platform:
BLE gateway provisioning, gateway/sensor registration, and reading sensor
data, backed by Coiliiot's staging sandbox (`coiliiot-sense-staging`), not
production.

This repo ships **compiled** SDKs and full documentation, not source —
see each platform's own README for install/usage details and its own
demo app to copy from freely.

## Two parts: Bluetooth and Cloud

The SDK comes in two parts that don't depend on each other:

| Part | What it does | Needs |
|---|---|---|
| **Bluetooth** | Find a gateway nearby, connect, send it WiFi details | Nothing from Coiliiot: no account, no Firebase |
| **Cloud** | Sign in, add gateways and sensors to an account, latest readings | A staging account (see below) |

| Your gateways… | Use |
|---|---|
| talk to Coiliiot's cloud | both parts |
| run custom firmware that talks to **your own** cloud | the Bluetooth part only |

The demo apps use both parts and start with sign-in, because the demo
gateways run Coiliiot's staging firmware, which needs the signed-in
account's ID when it gets its WiFi details. That's a need of the demo, not
of the Bluetooth part: with custom firmware and your own cloud, use the
Bluetooth part alone, with no Coiliiot account.

## Before you start

For the Cloud part, two things only Coiliiot can set up for you — reach
out before trying the demo apps' cloud steps or integrating the Cloud
part, or you'll be stuck at the sign-in screen or unable to provision a
gateway:

- **A staging test account.** There's no self-serve sign-up — sandbox
  accounts on `coiliiot-sense-staging` are provisioned individually per
  OEM, to keep each partner's test data isolated. Contact Coiliiot for a
  test account's email and password.
- **A gateway flashed for staging.** If your RG-RW10 gateway is already
  connected to production, it needs to be OTA'd to firmware pointed at
  `coiliiot-sense-staging` before it'll provision successfully against
  any of these demo apps — a gateway running production firmware will
  never appear to work here, since it's talking to a different Firebase
  project entirely. This isn't something you can do yourself; contact
  Coiliiot to have it OTA'd.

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
  part, `@coiliiot/sense-ble` (`coiliiot-sense-ble-0.2.0.tgz`), and its
  [README](react-native/sdk-ble/README.md). No Firebase packages needed.
- **[`react-native/sdk-cloud/`](react-native/sdk-cloud)** — the Cloud
  part, `@coiliiot/sense-cloud` (`coiliiot-sense-cloud-0.2.0.tgz`), and its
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

Release tags (e.g. `v0.3.0`) version the kit as a whole, while the
Android and React Native files carry that SDK's own package version. So
the `v0.3.0` release ships `coiliiot-sense-ble-0.2.0.tgz`,
`coiliiot-sense-cloud-0.2.0.tgz`, `coiliiot-sense-ble-0.2.0.aar` and
`coiliiot-sense-cloud-0.2.0.aar`: those are the right files to install.
The iOS zips (`CoiliiotSenseBLE-0.3.0.xcframework.zip`,
`CoiliiotSenseCloud-0.3.0.xcframework.zip`) are named after the release
tag instead.
