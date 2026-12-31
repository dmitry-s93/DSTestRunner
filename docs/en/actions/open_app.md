**English** | [Русский](../../ru/actions/open_app.md)

# Action: openApp

Starts the driver session and opens the mobile application.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ✅ |

## Signature

```kotlin
fun openApp(function: (OpenAppAction.() -> Unit)? = null): ActionData
```

## Usage example

```kotlin
before {
    step("01_before", openApp())
}
```

## Notes

- the driver class is taken from `Main.driverImpl`, an open driver session found before the new one is
  created is closed first;
- the device is taken from the pool of the `devices` of the configuration; a test waits for a free device
  and fails if no device is available;
- the application is started from the `appium:app` capability of the configuration, the capabilities of the
  device are merged with the capabilities of the `AppiumDriver` block;
- the action only opens the application, it does not wait for the screen to load: use `checkLoadPage` as the
  next step;
- the action has no parameters.
