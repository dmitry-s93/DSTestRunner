**English** | [Русский](../../ru/actions/close_browser.md)

# Action: closeBrowser

Closes the browser and ends the driver session.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ❌ | ❌ |

## Signature

```kotlin
fun closeBrowser(function: (CloseBrowserAction.() -> Unit)? = null): ActionData
```

## Usage example

```kotlin
after {
    step("01_after", closeBrowser())
}
```

## Notes

- the action calls `quit()` of the driver, the browser window is closed and the session of the Selenium
  server is released;
- call it in `after`, otherwise the browser stays open until the same thread starts the next test;
- the action has no parameters; closing a session that is not open only writes a warning to the log.
