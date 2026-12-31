**English** | [Русский](../../ru/actions/activate_app.md)

# Action: activateApp

Activates the mobile application.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ✅ |

## Signature

```kotlin
fun activateApp(bundleId: String? = null, function: (ActivateAppAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Required | Description |
|-----------|:--------:|-------------|
| `bundleId` | ❌ | Identifier of the application: `appium:appPackage` on Android or `appium:bundleId` on iOS by default |

## Usage example

```kotlin
// Returns to the application after another application was in the foreground
step("01", activateApp())

// Activates another application
step("02", activateApp("com.android.settings"))
```

## Notes

- the application is started or brought to the foreground, the state of its screens is kept;
- the identifiers are the package name on Android (`com.example.app`) and the bundle identifier on iOS
  (`com.example.app`), the default value is taken from the capabilities of the device;
- the action is implemented only by the mobile drivers, the web driver raises `NotImplementedError`.
