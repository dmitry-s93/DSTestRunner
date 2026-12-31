**English** | [Русский](../../ru/actions/is_app_installed.md)

# Action: isAppInstalled

Checks that the mobile application is installed on the device.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ✅ |

## Signature

```kotlin
fun isAppInstalled(bundleId: String? = null, function: (IsAppInstalledAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Required | Description |
|-----------|:--------:|-------------|
| `bundleId` | ❌ | Identifier of the application: `appium:appPackage` on Android or `appium:bundleId` on iOS by default |

## Usage example

```kotlin
step("01", isAppInstalled())

// Another application
step("02", isAppInstalled("com.example.app"))
```

## Notes

- the step becomes `FAILED` when the application is not installed and passes when it is installed;
- the identifiers are the package name on Android and the bundle identifier on iOS, the default value is
  taken from the capabilities of the device;
- the action is implemented only by the mobile drivers, the web driver raises `NotImplementedError`.
