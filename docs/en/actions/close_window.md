**English** | [Русский](../../ru/actions/close_window.md)

# Action: closeWindow

Closes the active window or the window with the specified page.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ❌ | ❌ |

## Signature

```kotlin
fun closeWindow(page: Page? = null, function: (CloseWindowAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Default | Description |
|-----------|---------|-------------|
| `page` | `null` | The page whose window is closed; when not set the active window is closed |

## Usage example

```kotlin
// Closes the active window
step("01", closeWindow())

// Closes the window with the page "OrderPage"
step("02", closeWindow(orderPage))
```

## Notes

- the window is matched by the URL of the current window of the browser: the URL must start with the URL of
  the page;
- after the window is closed the browser switches to the first remaining window;
- a window that is not found makes the step `FAILED`;
- the action closes the window of the browser, not the driver session: to end the session use `closeBrowser`.
