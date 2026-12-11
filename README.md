# sense-sdk-kit

Everything an OEM partner needs to build on the Coiliiot Sense platform:
BLE gateway provisioning, gateway/sensor registration, and reading sensor
data, backed by Coiliiot's staging sandbox (`coiliiot-sense-staging`), not
production.

This repo ships **compiled** SDKs and full documentation, not source —
see each platform's own README for install/usage details and its own
demo app to copy from freely.

## Before you start

Two things only Coiliiot can set up for you — reach out before trying to
run any of the demo apps or integrate an SDK, or you'll be stuck at the
sign-in screen or unable to provision a gateway:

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

- **[`react-native/sdk/`](react-native/sdk)** — compiled JS + type
  declarations (`lib/`), the packed installable tarball, and the full
  [API README](react-native/sdk/README.md). No TypeScript source.
- **[`react-native/demo/`](react-native/demo)** — a complete,
  buildable reference app. See
  [`react-native/demo/README.md`](react-native/demo/README.md) for
  setup, the test account, and troubleshooting.

## Android

- **[`android/sdk/`](android/sdk)** — the compiled `.aar` and the full
  [API README](android/sdk/README.md). No Kotlin source.
- **[`android/demo/`](android/demo)** — a complete, buildable native
  Kotlin/Compose reference app exercising the same flow as the RN
  demo, and verified end to end on real hardware. See
  [`android/demo/README.md`](android/demo/README.md) for setup, the test
  account, and what that real-device pass found.

This is for OEM partners building a native (or Kotlin Multiplatform)
Android app instead of React Native — a native Android library plugs
into a KMP app directly, with no bridge needed.

## iOS

- **[`ios/sdk/`](ios/sdk)** — the compiled `CoiliiotSenseSDK.xcframework`
  and the full [API README](ios/sdk/README.md). No Swift source, and no
  peer dependencies to add — unlike Android/React Native, Firebase is
  compiled directly into the framework.
- **[`ios/demo/`](ios/demo)** — a complete, buildable native SwiftUI
  reference app exercising the same flow as the other two demos, and
  verified end to end on real hardware. See
  [`ios/demo/README.md`](ios/demo/README.md) for setup, the test account,
  and what that real-device pass found.

This is for OEM partners building a native iOS app instead of React
Native. Read [`ios/sdk/README.md`](ios/sdk/README.md)'s note on Firebase
before integrating if your own app also uses Firebase for anything else.

## Distribution

Every platform ships from a [GitHub Release](../../releases) with its
compiled artifact attached (the iOS one as a zipped `.xcframework`), so
you don't need repo tree access to grab a copy — see each platform's own
README for the exact install command.

Release tags (e.g. `v0.2.0`) version the kit as a whole, while each
artifact's filename carries that SDK's own package version. So the
Android and React Native files in the `v0.2.0` release are still named
`coiliiot-sense-sdk-0.1.0.*`: that SDK's package version hasn't changed,
and those are the right files to install.
