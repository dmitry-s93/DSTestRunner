**English** | [Русский](../../ru/actions/open_browser.md)

# Action: openBrowser

Starts the driver session and opens the browser on the specified page.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ❌ | ❌ |

## Signature

```kotlin
fun openBrowser(
    page: Page,
    browserType: BrowserType = WebDriverConfig.browserType,
    function: (OpenBrowserAction.() -> Unit)? = null
): ActionData
```

## Parameters

| Parameter | Required | Description |
|-----------|:--------:|-------------|
| `page` | ✅ | The page to open; it becomes the current page of the test |
| `browserType` | ❌ | Browser for this session: `BrowserType.CHROME`, `FIREFOX`, `EDGE` or `SAFARI`; by default the `WebDriver.browser` value of the configuration |
| `function` | ❌ | Block of parameters, the action has no parameters of its own |

## Usage example

```kotlin
before {
    step("01_before", openBrowser(loginPage))
    step("02_before", checkLoadPage(loginPage))
}
```

Opening the page in another browser for one test:

```kotlin
step("01_before", openBrowser(loginPage, BrowserType.FIREFOX))
```

## Notes

- the driver class is taken from `Main.driverImpl`, an open driver session found before the new one is
  created is closed first;
- the URL of the page is built from `WebDriver.url` and `PageData.urlPath`; an empty URL makes the step
  `BROKEN` with `PageUrlNotSpecified`;
- the action only opens the page, it does not wait for it to load: use `checkLoadPage` as the next step;
- `browserType` overrides `WebDriver.browser` for this test only, the command line options of the selected
  browser (`ChromeOptions`, `FirefoxOptions`, `EdgeOptions`) are applied;
- the page passed to the action becomes the current page and defines the elements available for the
  deprecated string based calls.
