**English** | [Русский](../../ru/actions/install_app.md)

# Action: installApp

Installs the mobile application to the device.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ✅ |

## Signature

```kotlin
fun installApp(appPath: String? = null, function: (InstallAppAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Required | Description |
|-----------|:--------:|-------------|
| `appPath` | ❌ | Path to the application file or directory; by default the `appium:app` capability of the device |

## Usage example

```kotlin
// Installs the application of the configuration
step("01", installApp())

// Installs another build of the application
step("02", installApp("/home/user/builds/app-debug.apk"))
```

## Notes

- the path is resolved on the machine of the Appium server, not on the machine of the test runner;
- the action needs an open driver session: call it after `openApp`;
- the application is installed over the existing one, the data of the application is kept unless the
  capability `appium:fullReset` or `appium:noReset` of the configuration says otherwise;
- the action is implemented only by the mobile drivers, the web driver raises `NotImplementedError`.
