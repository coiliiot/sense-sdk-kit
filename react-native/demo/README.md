# Coiliiot Sense SDK Demo

A minimal React Native app demonstrating both parts of the SDK end to end:
sign in → provision a gateway over BLE (`@coiliiot/sense-ble`) → register
it → claim a sensor → read its latest data (`@coiliiot/sense-cloud`). This targets Coiliiot's **staging** sandbox
(`coiliiot-sense-staging`), not production — nothing here touches real
customer data.

All the actual logic lives in the SDK packages (`../sdk-ble`, `../sdk-cloud`); this app is
just a thin UI wrapper around its functions plus sign-in, in
[App.tsx](App.tsx).

The demo uses both parts of the SDK. **It starts with sign-in**: the
demo gateways run Coiliiot's staging firmware, and that firmware needs the
signed-in user's account ID along with the WiFi details. Each step on the
screen says which part it uses: sign-in, register and the sensor steps are
the Cloud part; scan and send WiFi details are the Bluetooth part. The
sandbox config in the code is only used by the Cloud part.

The Bluetooth part doesn't need the Cloud part. An app for custom firmware
that talks to your own cloud can use `@coiliiot/sense-ble` alone, with no
Coiliiot account.

## Setup

The SDK is referenced from `../sdk-ble/coiliiot-sense-ble-0.3.0.tgz` and
`../sdk-cloud/coiliiot-sense-cloud-0.3.0.tgz` — already wired up in
`package.json`:

```json
"@coiliiot/sense-ble": "file:../sdk-ble/coiliiot-sense-ble-0.3.0.tgz",
"@coiliiot/sense-cloud": "file:../sdk-cloud/coiliiot-sense-cloud-0.3.0.tgz"
```

These point at `.tgz` files, not folders, so npm extracts real files
into `node_modules` instead of symlinking — the same thing that happens
when installing from a registry or a release URL. (Earlier versions of
this app pointed at the `sdk/` folder directly, which npm symlinks; that
tripped up Metro, which doesn't resolve symlinks outside its project root
by default. Since this app is what OEM developers copy from to start
their own, it shouldn't model a dependency pattern that breaks for
anyone who reuses it as-is.)

```sh
npm install
```

iOS also needs CocoaPods:

```sh
bundle install    # first time only
bundle exec pod install
```

## Test account

Sign in with your own Coiliiot app account (the same email and password),
once we've turned on staging access for it. See
[Getting started](../../README.md#getting-started-test-with-your-own-gateway), step 1.

## Run

```sh
npm start          # Metro, in one terminal
npm run ios        # or: npm run android
```

## Before BLE provisioning will actually do anything

You need a physical Coiliiot RG-RW10 gateway on our staging server. A
gateway still on production will never appear to have provisioned
successfully against this app. You can move it yourself in the Coiliiot
app: update it to firmware 1.0.4 or later, then set it up again and choose
**Server: Staging**. See [Getting started](../../README.md#getting-started-test-with-your-own-gateway),
steps 3 and 4.

## A design choice worth knowing about

This app never registers a "default" Firebase app — no
`GoogleService-Info.plist`, no `google-services.json`, and the Android
build doesn't apply the Google Services Gradle plugin at all. The SDK's
`initSdk()` creates its own **named** Firebase app instance directly from
the config object in `App.tsx`, which is the whole point of that design —
it doesn't need a native app registration tied to this project's bundle
ID/package name. This should mean zero Firebase console setup is needed
for this demo specifically, but it hasn't been verified against a real
build in this environment (see below) — if you hit a native Firebase
initialization error at runtime, the fallback is to register this app's
bundle ID (`com.coiliiot.sensesdkdemo`) as a normal app under
`coiliiot-sense-staging` and add the resulting config files back in.

## Building from Android Studio

If you open `android/` directly in Android Studio (rather than running
`npm run android` from a terminal) and the build fails with something like:

```
Cause: error=2, No such file or directory
A problem occurred starting process 'command 'npx''
```

it's because Android Studio's embedded Gradle daemon inherits a minimal
PATH that doesn't include `npx` if it's managed by nvm (or installed via
Homebrew) — even though it works fine from your terminal. Fix it by adding
this line to `android/local.properties` (already gitignored, per-machine —
not something to commit):

```
node.executable=/absolute/path/to/your/node
```

Find your path with `which node` in the terminal where `npm run android`
works. Both `android/settings.gradle` (autolinking) and
`android/app/build.gradle` (codegen, JS bundling) pick this up
automatically from the same `node.executable` key; if it isn't set, they
fall back to plain `node` on the default PATH.

If instead Android Studio refuses to sync/build with an error like:

```
The project is using an incompatible version (AGP 9.2.1) of the Android
Gradle plugin. Latest supported version is AGP 8.13.1
```

your installed Android Studio is too old for the AGP version this project
uses (React Native 0.87 bundles AGP 9.2.1 by default). Update Android
Studio via **Android Studio → Check for Updates** — no project change
needed, since the project itself already builds fine at AGP 9.2.1 from
the command line.

This project requires Node ≥22 (see `engines` in `package.json`) — check
`node -v` before running `npm start` if you hit unexplained install or
Metro errors.
