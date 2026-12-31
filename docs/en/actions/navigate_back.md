**English** | [Русский](../../ru/actions/navigate_back.md)

# Action: navigateBack

Goes back to the previous page or screen.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ❌ |

## Signature

```kotlin
fun navigateBack(function: (NavigateBackAction.() -> Unit)? = null): ActionData
```

## Usage example

```kotlin
step("01", navigateBack())
step("02", checkLoadPage(loginPage))
```

## Notes

- on web the action calls `back()` of the browser history, on Android the back button of the device;
- the action has no parameters;
- the iOS driver does not implement the action: the call raises `NotImplementedError`, which aborts the test
  and is not converted to a `BROKEN` step. On iOS go back with `click` on the back button of the screen.
