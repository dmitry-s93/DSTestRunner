**English** | [Русский](../../ru/actions/disable_data_connection.md)

# Action: disableDataConnection

Disables the mobile data connection of the device.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ❌ |

## Signature

```kotlin
fun disableDataConnection(function: (DisableDataConnectionAction.() -> Unit)? = null): ActionData
```

## Usage example

```kotlin
step("01", disableDataConnection())
step("02", isExist(mainPage.offlineBanner))
step("03", enableDataConnection())
```

## Notes

- the data connection is disabled through the connection state of Appium, the connection is toggled only when
  the data is enabled;
- the setting is a state of the device, so it is kept until the next `enableDataConnection` call: call the
  action in `after` as well, when the test can fail after it;
- the action has no parameters; it is implemented only by the Android driver, the web and iOS drivers raise
  `NotImplementedError`.
