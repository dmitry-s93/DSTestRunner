**English** | [Русский](../ru/screenshots.md)

# Screenshots and comparison

A screenshot of a page takes the `checkLoadPage` action when the step calls `takeScreenshot { }`. The
screenshot is compared with the baseline image of the same test and step, so a change of the interface is
found by the test.

The format and the quality of the screenshots of failed steps are set by the `Screenshot` block of the
configuration, see [config_example.md](config_example.md#error-screenshot-format-and-quality).

## Contents

- [How a screenshot is taken](#how-a-screenshot-is-taken)
- [Screenshot settings](#screenshot-settings)
- [Baseline, actual and diff images](#baseline-actual-and-diff-images)
- [What is compared and what is ignored](#what-is-compared-and-what-is-ignored)
- [Areas of the screenshot](#areas-of-the-screenshot)
- [Ignored elements and rectangles](#ignored-elements-and-rectangles)
- [Long screenshots](#long-screenshots)
- [Pausing and JavaScript before a screenshot](#pausing-and-javascript-before-a-screenshot)
- [Workflow with baseline images](#workflow-with-baseline-images)
- [Test statuses of a screenshot step](#test-statuses-of-a-screenshot-step)
- [Web and mobile differences](#web-and-mobile-differences)

## How a screenshot is taken

```kotlin
step("01", checkLoadPage(mainPage) {
    takeScreenshot()
})
```

The step does the following:

1. checks that the page has loaded, as `checkLoadPage` always does;
2. waits `PageData.waitTimeBeforeScreenshot` of the page, then the settings of the driver pause and prepare
   the page: the web driver runs `Screenshot.executeJavaScriptBeforeScreenshot`, scrolls to the top of the
   page and removes the focus, all drivers wait `Screenshot.waitTimeBeforeScreenshot` and the mobile drivers
   hide the keyboard;
3. takes the screenshot: the full page on web, the full screen or a long screenshot on mobile;
4. adds the not compared areas and saves the actual image to the directory of the actual screenshots;
5. compares the actual image with the baseline image of the same test and step;
6. when the difference is larger than the allowed one, saves the diff image and marks the step `BROKEN`;
7. runs `Screenshot.executeJavaScriptAfterScreenshot` on web and adds the attachments to the reports.

The step of a comparison gets the sign `🖼` at the end of its name in the report.

## Screenshot settings

| Parameter | Default | Description |
|-----------|---------|-------------|
| `baselineScreenshotDir` | `""` | Directory of the baseline images |
| `actualScreenshotDir` | `""` | Directory of the actual and diff images |
| `allowableDifference` | `20` | Number of differing pixels that is allowed |
| `saveBaselineIfMissing` | `false` | Saves the actual image as the baseline when the baseline is missing |
| `waitTimeBeforeScreenshot` | `0` | Pause in milliseconds before the screenshot |
| `expandIgnoredAreasByPixels` | `0` | Expands the ignored areas by the number of pixels on each side |
| `executeJavaScriptBeforeScreenshot` | — | JavaScript file run before the screenshot, web only |
| `executeJavaScriptAfterScreenshot` | — | JavaScript file run after the screenshot, web only |
| `takeScreenshotOnError` | `true` | Takes a screenshot of the screen for a failed step |

Notes:

- both directories are mandatory for the comparison: when at least one of them is empty, a step with a
  screenshot becomes `BROKEN` with the message that the paths of the screenshots are not specified;
- the paths are absolute paths of the file system, the directories are created when they do not exist;
- the pause of the screenshot is the sum of `PageData.waitTimeBeforeScreenshot` and
  `Screenshot.waitTimeBeforeScreenshot`;
- the JavaScript files are read from the resources of the classpath, the values of the configuration are the
  full paths of the resources such as `js/before_screenshot.js`; the file is usually used to hide cursors,
  close banners or freeze animations.

## Baseline, actual and diff images

| Image | Where it is stored | When it is written |
|-------|--------------------|--------------------|
| Baseline | `<baselineScreenshotDir>/<testId>/<parentId>_<stepId>.png` | Taken from the existing file, written when `saveBaselineIfMissing` is enabled and the baseline is missing |
| Actual | `<actualScreenshotDir>/<sessionId>/<testId>/<parentId>_<stepId>.png` | Every step with a screenshot |
| Diff | `<actualScreenshotDir>/<sessionId>/<testId>/<parentId>_<stepId>_marked.png` | When the difference is larger than `allowableDifference` |

- `<testId>` is the identifier of the test from `@TestCase(id = "<id>", name = "<name>")`;
- `<parentId>` is the path of the parent steps with the dots replaced with underscores: the step `02` of the
  step `01` of the test `TEST_01` gives `TEST_01_01_02.png`;
- `<sessionId>` is the timestamp of the run, so the actual images of different runs do not overwrite each
  other, while the baseline image of a step has one path for all the runs;
- all three images are saved as PNG without loss, they are compared pixel by pixel;
- the actual image of a run with a new baseline contains the ignored areas drawn in gray, so the comparison
  of the images by eye shows the same areas that the comparison skips.

## What is compared and what is ignored

- the comparison is made on the area of the screenshot (`coordsToCompare` of the driver), not on the whole
  image when a part of it is cut off;
- the ignored areas are made gray in the actual image before the comparison, so a difference inside them is
  not found;
- `expandIgnoredAreasByPixels` grows every ignored area by the number of pixels on each side before the
  comparison: it is useful when the edge of an ignored block changes by a few pixels, for example when a
  block with a dynamic size is ignored;
- the number of differing pixels is compared with `allowableDifference`: a difference that is equal to the
  allowed one does not fail the step, a larger one saves the diff image.

## Areas of the screenshot

The screenshot is cropped to the element or the area:

```kotlin
step("01", checkLoadPage(mainPage) {
    takeScreenshot {
        elementScreenshot(mainPage.contentArea)
    }
})
```

- the area is set by `elementScreenshot(element)` of the step, the `PageData.workArea` of the page is used
  when the step does not set an element;
- without an area the whole page or the whole screen is taken: on web the full page, on mobile a long
  screenshot when it is possible;
- several elements are combined into one screenshot when `elementScreenshot` is called more than once: the
  areas are taken as a whole;
- an element with a `%s` placeholder in the locator takes the arguments as a parameter:
  `elementScreenshot(mainPage.row, "{RowName}")`.

## Ignored elements and rectangles

```kotlin
step("01", checkLoadPage(mainPage) {
    takeScreenshot {
        ignoreElement(mainPage.advertisingBanner)
        ignoreElement(Rectangle(0, 0, 1280, 40))
    }
})
```

- `ignoreElement(element, vararg locatorArguments)` ignores the element, the arguments replace the
  `%s` placeholders of its locator;
- `ignoreElement(rectangle)` ignores the area of the image in the pixels of the screenshot;
- the ignored elements and rectangles of the page data are added to the ones of the step:
  `PageData.ignoredElements` and `PageData.ignoredRectangles`;
- the ignored elements are searched by the locator before the screenshot, an element that is not found is
  skipped, the step does not fail; the search of the ignored elements does not scroll the page or the screen;
- the area of an ignored element is intersected with the area of the screenshot, so a part of the ignored
  element that is outside the screenshot does not change the comparison.

## Long screenshots

| Platform | How the long screenshot is taken |
|----------|----------------------------------|
| Web | The full page screenshot of the browser: AShot takes the screenshot part by part while the page is scrolled |
| Android, iOS | The screenshot parts of a scrollable screen are glued together, the height of the result is limited by four screens |

Notes:

- `longScreenshot = true` is the default of `takeScreenshot { }`; `longScreenshot = false` takes only the
  visible part of the page or the screen;
- a long screenshot of a mobile screen needs a scrollable area: when no scrollable area is found, an ordinary
  screenshot of the screen is taken;
- the scroll of a long screenshot may change the position of the screen: a step that expects the bottom of
  the page is written after the screenshot or restores the position itself;
- the long screenshot of Android and iOS is a maximum of four screens high, a longer content is cut at this
  height;
- the long screenshot is found by the comparison as well: the baseline image of the same height is compared
  with it.

## Pausing and JavaScript before a screenshot

```json
{
  "Screenshot": {
    "waitTimeBeforeScreenshot": 1000,
    "executeJavaScriptBeforeScreenshot": "js/before_screenshot.js",
    "executeJavaScriptAfterScreenshot": "js/after_screenshot.js"
  }
}
```

- the pause is useful for animations and asynchronous content: the screenshot is taken after the pause;
- `executeJavaScriptBeforeScreenshot` is run by the web driver before the pause and before the screenshot,
  the file `src/main/resources/js/before_screenshot.js` must exist;
- `executeJavaScriptAfterScreenshot` is run after the screenshot, for example to remove a style that was
  added by the first script;
- the scripts of the settings are run once per screenshot, they are not run for the error screenshots of
  failed steps.

## Workflow with baseline images

1. Run the tests the first time with `saveBaselineIfMissing` enabled: the baseline images are saved to
   `baselineScreenshotDir` and the steps of the comparison are marked `BROKEN` with the message that the
   baseline screenshot is missing.
2. Copy the directory of the baseline images to a repository or to a shared storage.
3. Run the tests again: the actual image is compared with the baseline image and the step passes when the
   difference is allowed.
4. When the interface is changed on purpose, delete the baseline image of the changed step or run the test
   again with `saveBaselineIfMissing` enabled and the deleted baseline, then commit the new baseline image.

Notes:

- the baseline images are compared by the path built from the test identifier and the step path: a renamed
  step or a changed step identifier means a new baseline image;
- the actual images of every run are kept in a directory of the run: clean the directory from time to time,
  the run does not remove the old images;
- the baseline images of mobile pages depend on the screen of the device: keep a separate directory for every
  device or screen size.

## Test statuses of a screenshot step

| Situation | Status of the step |
|-----------|--------------------|
| The difference is not larger than `allowableDifference` | `PASSED` |
| The difference is larger than `allowableDifference` | `BROKEN` |
| The baseline image is missing and `saveBaselineIfMissing` is disabled | `BROKEN` |
| The baseline image is missing and `saveBaselineIfMissing` is enabled | `BROKEN`, the baseline image is saved |
| The directories of the screenshots are not set | `BROKEN` |
| An error while the images are read or compared | `BROKEN`, the message has the error |

Notes:

- the step of a comparison is an optional step of the test: its failure does not stop the test, the test goes
  on;
- the status of the test is the worst status of its steps, so a step of a comparison with a difference makes
  the test failed in the report.

## Web and mobile differences

| Behaviour | Web | Android, iOS |
|-----------|-----|--------------|
| Screenshot of the full content | Full page screenshot | Long screenshot of the scrollable area, at most four screens |
| Preparation of the page | JavaScript before the screenshot, scroll to the top, focus is removed | The keyboard is hidden, a pause when it is set |
| Screenshot of an element | The area is cropped from the screenshot of the page | The area is cropped from the screenshot of the screen, the element must be visible |
| Area of the screenshot | The viewport with the full page | The viewport of the device, `AppiumDriver.viewportRect` may override it |
| Pause of the page | `PageData.waitTimeBeforeScreenshot` and `Screenshot.waitTimeBeforeScreenshot` | The same |
| Ignored elements | A hidden element is not found and skipped | The element is searched on the screen, the screen may be scrolled to it |
