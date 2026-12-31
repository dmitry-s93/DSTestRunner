**English** | [Русский](../../ru/actions/remove_app.md)

# Action: removeApp

Removes the mobile application from the device.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ✅ |

## Signature

```kotlin
fun removeApp(bundleId: String? = null, function: (RemoveAppAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Required | Description |
|-----------|:--------:|-------------|
| `bundleId` | ❌ | Identifier of the application: `appium:appPackage` on Android or `appium:bundleId` on iOS by default |

## Usage example

```kotlin
// Removes the application of the configuration
step("01", removeApp())

step("02", isAppInstalled())
```

## Notes

- the application is removed with its data, so the next `installApp` or `openApp` installs it again;
- the identifiers are the package name on Android and the bundle identifier on iOS, the default value is
  taken from the capabilities of the device;
- the action is implemented only by the mobile drivers, the web driver raises `NotImplementedError`.
