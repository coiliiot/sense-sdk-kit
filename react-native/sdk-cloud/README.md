# @coiliiot/sense-cloud (React Native, Cloud part)

The Cloud part of the Coiliiot Sense SDK: sign-in, gateway/sensor
registration, and reading sensor data. Setting a gateway up over Bluetooth
is the separate Bluetooth part, `@coiliiot/sense-ble`: see
[`../sdk-ble/`](../sdk-ble). The two don't depend on each other.

This is a sandbox SDK backed by Coiliiot's staging environment — not
production, and not the full Coiliiot Sense app or cloud. The walkthrough
below uses both parts, since a new gateway has to be set up over Bluetooth
before it can be added to an account.

> **Gateways on custom firmware that talks to your own cloud?** You only
> need the Bluetooth part.

A working reference app using every function below lives in the sibling
[`demo/`](../demo) directory of this repo.

## Install

Download both tarballs from the [latest release](https://github.com/coiliiot/sense-sdk-kit/releases/latest), then:

```
npm install ./coiliiot-sense-ble-0.3.0.tgz ./coiliiot-sense-cloud-0.3.0.tgz
```

Or install directly from the release URLs without downloading them first:

```
npm install https://github.com/coiliiot/sense-sdk-kit/releases/download/v0.3.0/coiliiot-sense-ble-0.3.0.tgz https://github.com/coiliiot/sense-sdk-kit/releases/download/v0.3.0/coiliiot-sense-cloud-0.3.0.tgz
```

Peer dependencies (install in your own app if not already present):
`react-native-ble-plx` for the Bluetooth part; `@react-native-firebase/app`,
`@react-native-firebase/auth`, `@react-native-firebase/database` and
`@react-native-firebase/firestore` for the Cloud part.

## Usage

```ts
import {
  scanForGateways,
  connectToGateway,
  sendWifiCredentials,
} from '@coiliiot/sense-ble';
import {
  initSdk,
  signIn,
  getCurrentUserId,
  registerGateway,
  listenForGateways,
  listenForSensors,
  registerSensor,
  getLatestSensorData,
} from '@coiliiot/sense-cloud';

// 1. Initialize the Cloud part once, with the config Coiliiot gives you for
//    the sandbox project. The Bluetooth part needs no setup.
await initSdk({
  apiKey: '...',
  appId: '...',
  projectId: 'coiliiot-sense-staging',
  databaseURL: 'https://coiliiot-sense-staging-default-rtdb.firebaseio.com',
  messagingSenderId: '...', // required, despite the name — Firebase rejects init without it
});

// 2. Sign in with the test account Coiliiot created for you.
//    There is no sign-up — accounts are provisioned per OEM, not self-serve.
await signIn('your-test-account@example.com', 'password');

// 2a. Restore whatever this user already registered — nothing else in the
//     SDK remembers this locally, so call this on every sign-in (not just
//     the first) and use it to skip straight past steps 3-6 for gateways
//     that already exist.
const stopListeningForGateways = listenForGateways(gateways => {
  console.log('already registered:', gateways);
});

// Steps 3-5 are the Bluetooth part.
// 3. Scan for gateways in BLE range. Finds gateways whose Bluetooth name
//    contains "Coiliiot"; pass `names` to look for other names. Gateways of
//    one model all advertise the same name, so if more than one is nearby,
//    this list — updated live as each is found — is the only way to tell
//    them apart (e.g. by signal strength). Stops automatically after 3s;
//    call again to restart.
const stopScan = scanForGateways(
  devices => console.log('found so far:', devices), // [{ id, model, rssi }, ...]
  err => console.error('scan error:', err),
  () => console.log('scan finished'),
  // { names: ['Coiliiot'] }, // optional: Bluetooth names (or parts) to look for
);

// 4. Connect to the one the user picked. No WiFi credentials are sent yet.
await connectToGateway('AABBCCDDEEFF');

// 5. Send WiFi credentials to the connected gateway and wait for it to
//    reach the cloud. Coiliiot's firmware needs the signed-in user's id as
//    accountId.
await sendWifiCredentials('AABBCCDDEEFF', 'my-wifi-ssid', 'my-wifi-password', {
  accountId: getCurrentUserId(),
  onProgress: stage => console.log('provisioning:', stage), // wifi_ok, ok, wifi_fail, or server_fail
});
// A 'wifi_fail' rejection means the connection is still open — call
// sendWifiCredentials() again with corrected credentials. A 'server_fail'
// rejection means the gateway is rebooting and the connection is gone —
// scan and connect again once it's back.
// A ProvisioningUnconfirmedError (from @coiliiot/sense-ble) means the
// Bluetooth link dropped, or no answer came within 90 s, after the gateway
// got the details: setup may still have worked, so try the next step.

// 6. Claim the gateway for your account.
await registerGateway('AABBCCDDEEFF');

// 7. Hold the button on a physical sensor for a few seconds to force it to
//    transmit, then watch for it in the live list — every sensor under the
//    gateway shows up here, tagged is_registered, not just unclaimed ones:
const unsubscribe = listenForSensors('AABBCCDDEEFF', sensors => {
  const unclaimed = sensors.filter(s => !s.is_registered);
  console.log('sensors not yet claimed:', unclaimed);
});

// 8. Claim one.
await registerSensor('AABBCCDDEEFF', '1122334455');

// 9. Read its latest value (works the same whether claimed or not).
const reading = await getLatestSensorData('AABBCCDDEEFF', '1122334455');
console.log(reading); // { last_seen, current_data: { temperature, humidity, ... }, rssi, battery }
// current_data includes the sensor's calibration offsets, the same values
// the Coiliiot app and the server API show.
```

### Undoing things

- `disconnectFromGateway(gatewayId)` — disconnect before sending credentials, if you change your mind.
- `removeGateway(gatewayId)` — releases the gateway and every sensor currently registered under it. If another account now owns the gateway, it only removes this account's leftover copy.
- `unregisterSensor(gatewayId, sensorId)` — releases a single sensor; its history is kept, not deleted.

## What this SDK does not do

No historical/aggregated data beyond the latest reading, no alerts or
notifications, no firmware OTA control, no fleet management, no access to
the hardware catalog beyond what's needed to label a sensor's own readings.
If you need any of that, talk to Coiliiot about your own backend
integration.

## Why there's no `pairSensor()`

Sensors and gateways don't know anything about ownership — a sensor just
transmits (on its own schedule, or immediately if you hold its button), and
any gateway in range relays whatever it hears. Ownership is decided entirely
by which account calls `registerSensor()`. `listenForSensors` just reflects
what's already arrived, tagged with whether anyone's claimed it yet.

## Why gateway ids come from `scanForGateways`, not the BLE connection itself

The BLE library's own device identifier (`Device.id`) is a
platform/session-scoped value (a CoreBluetooth UUID on iOS, a MAC address on
Android) — it's not the gateway's real hardware id, and nothing else in the
system ever sees it. `scanForGateways` decodes the actual gateway id from
the advertisement's `manufacturerData`, the same way the main Coiliiot Sense
app does, so the id you get here is the same one you'd see anywhere else —
and the one `registerGateway()` expects.
