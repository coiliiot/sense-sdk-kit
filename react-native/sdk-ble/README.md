# @coiliiot/sense-ble (React Native, Bluetooth part)

The Bluetooth part of the Coiliiot Sense SDK, for apps whose gateways run
**custom firmware that talks to your own cloud**. It finds gateways nearby,
connects to one, and sends it your WiFi network's name and password. That's
all: no sign-in, no Coiliiot cloud and no Firebase. Everything after setup
(devices, readings, alarms) is between the gateway and your own cloud.

If your gateways use Coiliiot's cloud, also use the Cloud part,
`@coiliiot/sense-cloud`: see [`../sdk-cloud/`](../sdk-cloud). The two don't depend on each other. Coiliiot's standard
firmware also needs `accountId` set to the signed-in user's id (see
`accountId` below).

## Install

Download `coiliiot-sense-ble-0.3.0.tgz` from the
[latest release](https://github.com/coiliiot/sense-sdk-kit/releases/latest),
then:

```
npm install ./coiliiot-sense-ble-0.3.0.tgz
npm install react-native-ble-plx
```

Or install straight from the release URL:

```
npm install https://github.com/coiliiot/sense-sdk-kit/releases/download/v0.3.0/coiliiot-sense-ble-0.3.0.tgz
```

`react-native-ble-plx` is the only package you need to add. None of the
`@react-native-firebase/*` packages are needed: this package contains no
cloud code at all.

Your app also needs the usual Bluetooth setup: on iOS an
`NSBluetoothAlwaysUsageDescription` entry in `Info.plist`; on Android the
`BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT` (Android 12+) or
`ACCESS_FINE_LOCATION` (older) permissions in your manifest. The SDK asks
for the Android permissions itself when you start a scan.

## Usage

```ts
import {
  scanForGateways,
  connectToGateway,
  sendWifiCredentials,
} from '@coiliiot/sense-ble';

// 1. Scan for gateways nearby. `names` lists the Bluetooth names (or parts of
//    names) your gateways advertise. Coiliiot tells you yours when it hands
//    over your firmware. Case, spaces, dashes and underscores are ignored.
//    The list updates live as each gateway is found. Gateways of one model
//    all advertise the same name, so show signal strength to let the user
//    pick. Stops automatically after 3s; call again to restart.
const stopScan = scanForGateways(
  devices => console.log('found so far:', devices), // [{ id, model, rssi }, ...]
  err => console.error('scan error:', err),
  () => console.log('scan finished'),
  { names: ['AcmeHub'] },
);

// 2. Connect to the one the user picked. Nothing is sent yet.
await connectToGateway('AABBCCDDEEFF');

// 3. Send the WiFi name and password and wait for the gateway's answer.
await sendWifiCredentials('AABBCCDDEEFF', 'my-wifi-ssid', 'my-wifi-password', {
  onProgress: stage => console.log('setup:', stage), // wifi_ok, ok, wifi_fail, or server_fail
  // accountId: 'abc123', // only if your firmware expects one, see below
});
```

`id` is the gateway's hardware id, the same one printed on its label. Your
own cloud will see the gateway under that id.

### What the gateway answers

| Stage | Meaning | What to do |
|---|---|---|
| `wifi_ok` | Joined your WiFi network | Wait, the gateway is now contacting your cloud |
| `ok` | Reached your cloud. Setup is done | Nothing. The gateway closes the Bluetooth connection itself |
| `wifi_fail` | Couldn't join that WiFi network | The connection is still open: call `sendWifiCredentials()` again with corrected details |
| `server_fail` | Joined WiFi but couldn't reach your cloud | The gateway restarts, so the connection is gone: scan and connect again once it's back |

`sendWifiCredentials()` resolves on `ok` and rejects on `wifi_fail` or
`server_fail`; `onProgress` sees every stage, so you can tell those two
apart.

**If the answer never arrives.** The gateway's WiFi and Bluetooth share one
antenna, so the Bluetooth link sometimes drops right after the gateway joins
WiFi, before its answer reaches the phone. If the gateway already received
the WiFi details when that happens, or no answer comes within 90 seconds,
`sendWifiCredentials()` fails with `ProvisioningUnconfirmedError`. Setup may still have
worked: check whether the gateway shows up in your cloud, and if it doesn't,
scan, connect and send the details again. Catch it with `err instanceof ProvisioningUnconfirmedError`.

### `accountId`

The SDK always writes three lines to the gateway: WiFi name, password, then
`accountId`. Leave `accountId` out unless your firmware was built to use it
(for example, to know which of your accounts the gateway belongs to). Left
out, the third line is sent empty.

### Changing your mind

`disconnectFromGateway(gatewayId)` closes the connection before you send
anything.
