**English** | [Русский](../../ru/actions/enable_data_connection.md)

# Action: enableDataConnection

Enables the mobile data connection of the device.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ❌ |

## Signature

```kotlin
fun enableDataConnection(function: (EnableDataConnectionAction.() -> Unit)? = null): ActionData
```

## Usage example

```kotlin
after {
    step("01_after", enableDataConnection())
    step("02_after", closeApp())
}
```

## Notes

- the data connection is enabled through the connection state of Appium, the connection is toggled only when
  the data is disabled;
- the state of the connection is shared by the tests of the same device: the action is useful in `after` of
  a test that disables the connection;
- the action has no parameters; it is implemented only by the Android driver, the web and iOS drivers raise
  `NotImplementedError`.
