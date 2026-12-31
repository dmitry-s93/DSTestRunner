**English** | [Русский](../../ru/actions/terminate_app.md)

# Action: terminateApp

Terminates the mobile application.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ✅ |

## Signature

```kotlin
fun terminateApp(bundleId: String? = null, function: (TerminateAppAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Required | Description |
|-----------|:--------:|-------------|
| `bundleId` | ❌ | Identifier of the application: `appium:appPackage` on Android or `appium:bundleId` on iOS by default |

## Usage example

```kotlin
// Terminates the application of the configuration
step("01", terminateApp())

// Checks that the application is started from scratch
step("02", terminateApp())
step("03", activateApp())
step("04", checkLoadPage(splashPage))
```

## Notes

- the application is terminated, but the driver session stays open: the next step continues to work with
  the device;
- the identifiers are the package name on Android and the bundle identifier on iOS, the default value is
  taken from the capabilities of the device;
- the action is implemented only by the mobile drivers, the web driver raises `NotImplementedError`.
