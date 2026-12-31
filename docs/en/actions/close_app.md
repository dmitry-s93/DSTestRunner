**English** | [Русский](../../ru/actions/close_app.md)

# Action: closeApp

Closes the mobile application and ends the driver session.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ✅ |

## Signature

```kotlin
fun closeApp(function: (CloseAppAction.() -> Unit)? = null): ActionData
```

## Usage example

```kotlin
after {
    step("01_after", closeApp())
}
```

## Notes

- the action calls `quit()` of the driver and returns the device to the pool of the `DeviceFactory`, so the
  device becomes available for the next test;
- call it in `after`, otherwise the device stays busy until the same thread starts the next test;
- the action has no parameters; closing a session that is not open only writes a warning to the log.
