**English** | [Русский](../../ru/actions/switch_to_window.md)

# Action: switchToWindow

Switches to the first other window or to the window with the specified page.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ❌ | ❌ |

## Signature

```kotlin
fun switchToWindow(page: Page? = null, function: (SwitchToWindowAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Default | Description |
|-----------|---------|-------------|
| `page` | `null` | The page whose window is needed; when not set the first other window is selected |

## Usage example

```kotlin
// Switches to the first other window
step("01", switchToWindow())

// Switches to the window with the page "OrderPage"
step("02", switchToWindow(orderPage))

// Works with the new window and returns back
step("03", click(orderPage.confirmButton))
step("04", switchToWindow(mainPage))
```

## Notes

- the window is matched by the URL of the current window of the browser: the URL must start with the URL of
  the page, so the window must already be opened on that page;
- a window that is not found makes the step `FAILED` and the browser returns to the original window;
- the action does not change the current page of the test, only the active window of the browser;
- the deprecated overload `switchToWindow(pageData)` accepts `PageData` instead of `Page`.
