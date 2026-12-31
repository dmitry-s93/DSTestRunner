**English** | [Русский](../../ru/actions/set_network_speed.md)

# Action: setNetworkSpeed

Sets the network throughput mode of an Android device or emulator.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ❌ |

## Signature

```kotlin
fun setNetworkSpeed(networkSpeed: NetworkSpeed, function: (SetNetworkSpeedAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Default | Description |
|-----------|---------|-------------|
| `networkSpeed` | — | Throughput mode of the network connection: `NetworkSpeed.GSM`, `NetworkSpeed.SCSD`, `NetworkSpeed.GPRS`, `NetworkSpeed.EDGE`, `NetworkSpeed.UMTS`, `NetworkSpeed.HSDPA`, `NetworkSpeed.LTE`, `NetworkSpeed.EVDO` or `NetworkSpeed.FULL` |

The throughput of the modes is taken from the `-netspeed` parameter of the Android Emulator:

| Mode | Throughput (up / down) |
|------|------------------------|
| `NetworkSpeed.GSM` | GSM/CSD: 14.4 kbps / 14.4 kbps |
| `NetworkSpeed.SCSD` | HSCSD: 14.4 kbps / 57.6 kbps |
| `NetworkSpeed.GPRS` | GPRS: 28.8 kbps / 57.6 kbps |
| `NetworkSpeed.EDGE` | EDGE/EGPRS: 473.6 kbps / 473.6 kbps |
| `NetworkSpeed.UMTS` | UMTS/3G: 384.0 kbps / 384.0 kbps |
| `NetworkSpeed.HSDPA` | HSDPA: 5760.0 kbps / 13,980.0 kbps |
| `NetworkSpeed.LTE` | LTE: 58,000 kbps / 173,000 kbps |
| `NetworkSpeed.EVDO` | EVDO: 75,000 kbps / 280,000 kbps |
| `NetworkSpeed.FULL` | No limit, the default mode |

## Usage example

```kotlin
step("01", setNetworkSpeed(NetworkSpeed.LTE))
step("02", click(mainPage.refreshButton))
after {
    step("01_after", setNetworkSpeed(NetworkSpeed.FULL))
}
```

## Notes

- the mode is set by the emulator command of Appium, `mobile: networkSpeed`, the constant of the action
  is passed to the command as the same constant of the Appium enumeration;
- the mode is a state of the device, so it is kept until the next `setNetworkSpeed` call: call the action
  in `after` as well, when the test can fail after it;
- the action is implemented only by the Android driver, the web and iOS drivers raise
  `NotImplementedError`.
