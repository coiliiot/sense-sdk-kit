# Coiliiot Sense SDK (Android, Bluetooth part)

The Bluetooth part of the Coiliiot Sense SDK, for apps whose gateways run
**custom firmware that talks to your own cloud**. It finds gateways nearby,
connects to one, and sends it your WiFi network's name and password. That's
all: no sign-in, no Coiliiot cloud and no Firebase. Everything after setup
(devices, readings, alarms) is between the gateway and your own cloud.

If your gateways use Coiliiot's cloud, add the Cloud part too:
[`../sdk-cloud/`](../sdk-cloud/). The two don't depend on each other. Coiliiot's standard
firmware also needs `accountId` set to the signed-in user's id (see
`accountId` below).

## Install

Download `coiliiot-sense-ble-0.3.0.aar` from the
[latest release](https://github.com/coiliiot/sense-sdk-kit/releases/latest)
into your project (e.g. a `libs/` folder):

```kotlin
// app/build.gradle.kts
dependencies {
    implementation(files("libs/coiliiot-sense-ble-0.3.0.aar"))
    // A raw .aar doesn't bring its own dependencies, so add this one:
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
}
```

No Firebase dependencies are needed. Minimum Android 7.0 (API 24).

The library's manifest declares `BLUETOOTH_SCAN` (with `neverForLocation`),
`BLUETOOTH_CONNECT` and `ACCESS_FINE_LOCATION`. Your Activity must still
**request** them at runtime before scanning: `BLUETOOTH_SCAN` and
`BLUETOOTH_CONNECT` on Android 12+, `ACCESS_FINE_LOCATION` below that. A
library can't show the system permission dialog itself, so
`scanForGateways()` reports an error through `onError` if they're missing.

## Usage

```kotlin
import com.coiliiot.sensesdk.SenseBle
import com.coiliiot.sensesdk.connectToGateway
import com.coiliiot.sensesdk.scanForGateways
import com.coiliiot.sensesdk.sendWifiCredentials

// 1. Initialize once, e.g. in Application.onCreate().
SenseBle.init(context)

// 2. Scan for gateways nearby. `names` lists the Bluetooth names (or parts of
//    names) your gateways advertise. Coiliiot tells you yours when it hands
//    over your firmware. Case, spaces, dashes and underscores are ignored.
//    The list updates live as each gateway is found. Gateways of one model
//    all advertise the same name, so show signal strength to let the user
//    pick. Stops automatically after 3s; call again to restart.
val stopScan = scanForGateways(
    names = listOf("AcmeHub"),
    onUpdate = { devices -> println("found so far: $devices") }, // List<DiscoveredGateway>
    onError = { e -> println("scan error: $e") },
    onScanEnd = { println("scan finished") },
)

// 3. Connect to the one the user picked (suspend function). Nothing is sent yet.
connectToGateway("AABBCCDDEEFF")

// 4. Send the WiFi name and password and wait for the gateway's answer.
sendWifiCredentials("AABBCCDDEEFF", "my-wifi-ssid", "my-wifi-password") { stage ->
    println("setup: $stage") // WIFI_OK, OK, WIFI_FAIL, or SERVER_FAIL
}
// With an account id, only if your firmware expects one (see below):
// sendWifiCredentials("AABBCCDDEEFF", "my-wifi-ssid", "my-wifi-password", accountId = "abc123")
```

`DiscoveredGateway.id` is the gateway's hardware id, the same one printed on
its label. Your own cloud will see the gateway under that id.

### What the gateway answers

| Stage | Meaning | What to do |
|---|---|---|
| `WIFI_OK` | Joined your WiFi network | Wait, the gateway is now contacting your cloud |
| `OK` | Reached your cloud. Setup is done | Nothing. The gateway closes the Bluetooth connection itself |
| `WIFI_FAIL` | Couldn't join that WiFi network | The connection is still open: call `sendWifiCredentials()` again with corrected details |
| `SERVER_FAIL` | Joined WiFi but couldn't reach your cloud | The gateway restarts, so the connection is gone: scan and connect again once it's back |

`sendWifiCredentials()` returns on `OK` and throws on `WIFI_FAIL` or
`SERVER_FAIL`; `onProgress` sees every stage, so you can tell those two
apart.

**If the answer never arrives.** The gateway's WiFi and Bluetooth share one
antenna, so the Bluetooth link sometimes drops right after the gateway joins
WiFi, before its answer reaches the phone. If the gateway already received
the WiFi details when that happens, or no answer comes within 90 seconds,
`sendWifiCredentials()` fails with `ProvisioningUnconfirmedException`. Setup may still have
worked: check whether the gateway shows up in your cloud, and if it doesn't,
scan, connect and send the details again. Catch it with `catch (e: ProvisioningUnconfirmedException)`.

### `accountId`

The SDK always writes three lines to the gateway: WiFi name, password, then
`accountId`. Leave `accountId` out unless your firmware was built to use it
(for example, to know which of your accounts the gateway belongs to). Left
out, the third line is sent empty.

### Changing your mind

`disconnectFromGateway(gatewayId)` closes the connection before you send
anything.
