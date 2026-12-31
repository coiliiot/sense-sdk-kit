# @coiliiot/sense-ble (React Native, Bluetooth part)

The Bluetooth part of the Coiliiot Sense SDK, for apps whose gateways run
**custom firmware that talks to your own cloud**. It finds gateways nearby,
connects to one, sends it your WiFi network's name and password, and can start
a firmware update. That's all: no sign-in, no Coiliiot cloud and no Firebase. Everything after setup
(devices, readings, alarms) is between the gateway and your own cloud.

If your gateways use Coiliiot's cloud, also use the Cloud part,
`@coiliiot/sense-cloud`: see [`../sdk-cloud/`](../sdk-cloud). The two don't depend on each other. Coiliiot's standard
firmware also needs `accountId` set to the signed-in user's id (see
`accountId` below).

## Install

Download `coiliiot-sense-ble-0.4.0.tgz` from the
[latest release](https://github.com/coiliiot/sense-sdk-kit/releases/latest),
then:

```
npm install ./coiliiot-sense-ble-0.4.0.tgz
npm install react-native-ble-plx
```

Or install straight from the release URL:

```
npm install https://github.com/coiliiot/sense-sdk-kit/releases/download/v0.4.0/coiliiot-sense-ble-0.4.0.tgz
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
  startFirmwareUpdate,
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

If you leave `names` out, only gateways with "Coiliiot" in their name are
listed. So if yours advertises as "AcmeHub RW10", pass `names: ['AcmeHub']`.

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

### Updating the firmware

`startFirmwareUpdate()` replaces step 3 when you also want to install a new
firmware version. The phone sends the gateway a download link and the WiFi
details; the gateway joins WiFi and downloads the file itself. The gateway
must be waiting for setup: hold its **Reset** button for 5 seconds first.

```ts
const result = await startFirmwareUpdate(
  'AABBCCDDEEFF',
  'my-wifi-ssid',
  'my-wifi-password',
  'https://example.com/firmware-1.2.0.bin',
  '1.2.0', // the version of that file
  { onProgress: stage => console.log('update:', stage) },
);
```

- The url must start with `https://` and point straight at the file. Don't use
  a link that redirects.
- Keep the gateway plugged in. The download can take a few minutes.

| How it ends | Meaning | What to do |
|---|---|---|
| Resolves with `'update_started'` | The download began, then the gateway closed the Bluetooth connection, as it does when it restarts into the new firmware | This isn't proof that the install worked: check the version the gateway reports to your cloud |
| Resolves with `'already_installed'` | The gateway already runs this version. It skipped the update and finished normal setup | Nothing |
| `InvalidFirmwareUpdateError` | The url or version can't be used | Fix it. Nothing was sent, and the connection is still open |
| `FirmwareUpdateNotSupportedError` | The gateway's firmware is older than 1.0.4 and can't be updated this way | Nothing was sent, and the connection is still open |
| `FirmwareUpdateFailedError` | The download or install failed. The gateway keeps its old firmware | The connection is still open: check the link and call `startFirmwareUpdate()` again |
| `ProvisioningUnconfirmedError` | Contact was lost before the download began, or there was no outcome after 10 minutes | Check the version in your cloud; if it's still the old one, scan, connect and try again |

Wrong WiFi details and an unreachable cloud fail the same way as in
`sendWifiCredentials()`. `onProgress` reports the same stages plus `ota_start` (download began) and
`ota_fail`.

The gateway remembers the update until the Bluetooth connection closes. To
set up WiFi *without* the update after a failure, call
`disconnectFromGateway()`, then scan and connect again.

### `accountId`

The SDK always writes three lines to the gateway: WiFi name, password, then
`accountId`. Leave `accountId` out unless your firmware was built to use it
(for example, to know which of your accounts the gateway belongs to). Left
out, the third line is sent empty.

### Changing your mind

`disconnectFromGateway(gatewayId)` closes the connection before you send
anything.
