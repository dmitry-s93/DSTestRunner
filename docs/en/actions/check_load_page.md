**English** | [Русский](../../ru/actions/check_load_page.md)

# Action: checkLoadPage

Checks that the specified page has loaded and, when requested, takes a screenshot of the page.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Signature

```kotlin
fun checkLoadPage(page: Page, function: (CheckLoadPageAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Default | Description |
|-----------|---------|-------------|
| `page` | — | The page to check; it becomes the current page of the test |
| `takeScreenshot(takeScreenshot: Boolean = true, function: (TakeScreenshot.() -> Unit)? = null)` | screenshot is not taken | Takes a screenshot of the page and compares it with the baseline image |
| `skipPreloaderCheck()` | off | Ignores the elements of the `PreloaderElements` block for this step |
| `longScreenshot` (inside `takeScreenshot`) | `true` | Takes a full page screenshot instead of the visible area |
| `elementScreenshot(element, vararg locatorArguments)` (inside `takeScreenshot`) | — | Takes a screenshot of the specified element only |
| `ignoreElement(element, vararg locatorArguments)` (inside `takeScreenshot`) | — | Ignores the element in the comparison |
| `ignoreElement(rectangle: Rectangle)` (inside `takeScreenshot`) | — | Ignores the area in the comparison |

## Usage example

```kotlin
// Checks that the page has loaded
step("01", checkLoadPage(loginPage))

// Checks the page and takes a screenshot
step("02", checkLoadPage(mainPage) {
    takeScreenshot()
})

// Checks the page, ignores the preloader and the dynamic block in the screenshot
step("03", checkLoadPage(mainPage) {
    skipPreloaderCheck()
    takeScreenshot {
        ignoreElement(mainPage.userNameLabel)
        ignoreElement(Rectangle(0, 0, 1280, 60))
    }
})

// Takes a screenshot of one element and renames the step
step("04", checkLoadPage(mainPage) {
    takeScreenshot {
        longScreenshot = false
        elementScreenshot(mainPage.sidebar)
    }
}, name = "Main page with the sidebar")
```

## Notes

- the page is checked up to `WebDriver.pageLoadTimeout` (web) or `AppiumDriver.pageLoadTimeout` (mobile):
  the identifier of the page must be found and the elements of the `PreloaderElements` block must not be
  displayed; on web the current URL must also start with the URL of the page;
- the step becomes `FAILED` when the page did not load in time or when the URL does not match the page URL,
  and `BROKEN` when the URL of the page cannot be built;
- the screenshot is compared with the baseline image of the same test and step, the comparison settings are
  taken from the `Screenshot` block of the configuration;
- the elements of the page are added to the ignored areas and to the screenshot area from the page data:
  `PageData.ignoredElements`, `PageData.ignoredRectangles` and `PageData.workArea`; `workArea` is used as the
  screenshot area when neither the page nor `takeScreenshot` sets an element;
- `PageData.waitTimeBeforeScreenshot` pauses the action before the screenshot, the pause is added to the
  `Screenshot.waitTimeBeforeScreenshot` of the configuration;
- on mobile drivers the URL of the page is not checked. A page with `urlPath` whose load check fails raises
  `NotImplementedError` on mobile, because the URL of the current page cannot be read there; leave `urlPath`
  unset in `PageData` of mobile pages.
