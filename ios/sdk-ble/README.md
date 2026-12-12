# CoiliiotSenseBLE (iOS, Bluetooth part)

The Bluetooth part of the Coiliiot Sense SDK, for apps whose gateways run
**custom firmware that talks to your own cloud**. It finds gateways nearby,
connects to one, and sends it your WiFi network's name and password. That's
all: no sign-in, no Coiliiot cloud and no Firebase inside. Everything after
setup (devices, readings, alarms) is between the gateway and your own cloud.

If your gateways use Coiliiot's cloud, add the Cloud part too:
[`../sdk-cloud/`](../sdk-cloud/). The two don't depend on each other. Coiliiot's standard
firmware also needs `accountId` set to the signed-in user's id (see
`accountId` below).

## Install

Download and unzip `CoiliiotSenseBLE-0.3.0.xcframework.zip` from the
[latest release](https://github.com/coiliiot/sense-sdk-kit/releases/latest),
then drag `CoiliiotSenseBLE.xcframework` into your Xcode project (or add it
under your target's **Frameworks, Libraries, and Embedded Content**, set to
**Embed & Sign**). There are no other dependencies.

Add an `NSBluetoothAlwaysUsageDescription` entry to your app's `Info.plist`.
iOS shows the Bluetooth permission prompt itself the first time you scan; if
the user declines, `onError` reports it.

Minimum iOS 15.0.

## Usage

```swift
import CoiliiotSenseBLE

// 1. Scan for gateways nearby. `names` lists the Bluetooth names (or parts of
//    names) your gateways advertise. Coiliiot tells you yours when it hands
//    over your firmware. Case, spaces, dashes and underscores are ignored.
//    The list updates live as each gateway is found. Gateways of one model
//    all advertise the same name, so show signal strength to let the user
//    pick. Stops automatically after 3s; call again to restart.
let stopScan = scanForGateways(
    names: ["AcmeHub"],
    onUpdate: { devices in print("found so far: \(devices)") }, // [DiscoveredGateway]
    onError: { error in print("scan error: \(error)") },
    onEnd: { print("scan finished") }
)

// 2. Connect to the one the user picked. Nothing is sent yet.
try await connectToGateway("AABBCCDDEEFF")

// 3. Send the WiFi name and password and wait for the gateway's answer.
try await sendWifiCredentials(
    "AABBCCDDEEFF",
    ssid: "my-wifi-ssid",
    password: "my-wifi-password",
    // accountId: "abc123", // only if your firmware expects one, see below
    onProgress: { stage in print("setup: \(stage)") } // .wifiOk, .ok, .wifiFail, or .serverFail
)
```

`DiscoveredGateway.id` is the gateway's hardware id, the same one printed on
its label. Your own cloud will see the gateway under that id.

### What the gateway answers

| Stage | Meaning | What to do |
|---|---|---|
| `.wifiOk` | Joined your WiFi network | Wait, the gateway is now contacting your cloud |
| `.ok` | Reached your cloud. Setup is done | Nothing. The gateway closes the Bluetooth connection itself |
| `.wifiFail` | Couldn't join that WiFi network | The connection is still open: call `sendWifiCredentials()` again with corrected details |
| `.serverFail` | Joined WiFi but couldn't reach your cloud | The gateway restarts, so the connection is gone: scan and connect again once it's back |

`sendWifiCredentials()` returns on `.ok` and throws on `.wifiFail` or
`.serverFail`; `onProgress` sees every stage, so you can tell those two
apart.

**If the answer never arrives.** The gateway's WiFi and Bluetooth share one
antenna, so the Bluetooth link sometimes drops right after the gateway joins
WiFi, before its answer reaches the phone. If the gateway already received
the WiFi details when that happens, or no answer comes within 90 seconds,
`sendWifiCredentials()` fails with `SenseBleError.provisioningUnconfirmed`. Setup may still have
worked: check whether the gateway shows up in your cloud, and if it doesn't,
scan, connect and send the details again. Catch it with `catch SenseBleError.provisioningUnconfirmed`.

### `accountId`

The SDK always writes three lines to the gateway: WiFi name, password, then
`accountId`. Leave `accountId` out unless your firmware was built to use it
(for example, to know which of your accounts the gateway belongs to). Left
out, the third line is sent empty.

### Changing your mind

`disconnectFromGateway(gatewayId)` closes the connection before you send
anything.
