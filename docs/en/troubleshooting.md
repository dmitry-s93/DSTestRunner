**English** | [Русский](../ru/troubleshooting.md)

# Troubleshooting

The messages that the runner writes to the console and what to do about them. The configuration itself is
described in [config_example.md](config_example.md), the actions in [actions.md](actions.md).

## Contents

- [The run does not start](#the-run-does-not-start)
- [The configuration is read with a warning](#the-configuration-is-read-with-a-warning)
- [A step fails with BROKEN](#a-step-fails-with-broken)
- [A step fails with FAILED](#a-step-fails-with-failed)
- [The test is aborted by an error](#the-test-is-aborted-by-an-error)
- [Nothing is written to the reports](#nothing-is-written-to-the-reports)
- [Mobile devices](#mobile-devices)
- [Screenshots and comparison](#screenshots-and-comparison)
- [Logs](#logs)

## The run does not start

The runner stops before the tests when the configuration or the reporters cannot be prepared.

| Message in the log | Cause and what to do |
|--------------------|----------------------|
| `An error occurred while reading the config` | The configuration file is missing or is not valid JSON. The name of the file is printed by the line `The settings from the "..." file are used`; the file must be a resource on the classpath, `src/main/resources/configuration.json` by default |
| `JSONObject["..."] not found.` | A required parameter of the configuration is missing, the message names it. The required parameters are listed in [config_example.md](config_example.md) |
| `Failed to load resource: js/before_screenshot.js` | A file of the settings `executeJavaScriptBeforeScreenshot` or `executeJavaScriptAfterScreenshot` is missing in the resources |
| `Could not find class 'driver.web.WebDriver'` | The value of `Main.driverImpl` is wrong. The available drivers are `driver.web.WebDriver`, `driver.mobile.AndroidAppiumDriver` and `driver.mobile.IOSAppiumDriver` |
| `Unable to find TestList` | The class of the list of tests is missing. `Main.testSource` is a class that implements `test.TestList` |
| `Database Reporter config must contain "projectId"` | The `DatabaseReporter` block has no `projectId` |
| `Invalid "projectId" value in Database Reporter config` | The value of `projectId` is not a UUID |
| `Project not found: ...` | The project does not exist in the database of the report application: create it there first, the runner does not create projects |
| `An error occurred while preparing the reporters` | The reporter could not be prepared: the directory of the report cannot be created or the database is not available |

Notes:

- the runner fails on start when the parameters of the reporters are not valid: the blocks of the reporters
  that are not listed in `Main.reporterImpl` are not read, so an invalid block of a disabled reporter does not
  stop the run;
- the error of a step of the run is printed with the stack trace of the exception: the last lines of the
  stack trace name the parameter and the file.

## The configuration is read with a warning

The run continues with a value that the runner has chosen itself.

| Message in the log | What the runner does |
|--------------------|----------------------|
| `Invalid value "..." of the parameter errorScreenshotFormat. The format WebP is used` | The format is replaced with `WebP` |
| `Value ... of the parameter errorScreenshotQuality is out of range 10-100. The quality ... is used` | The quality is clamped to the nearest bound |
| `Parameter currentScreenshotDir is deprecated, use actualScreenshotDir` | The old name of a parameter is accepted, the new name is used when both are set |
| `Invalid logging level specified ("..."). The logging level will be set to "WARN".` | The message names `WARN`, the level in use stays `INFO`: set `DEBUG`, `INFO`, `WARN` or `ERROR` |
| `Database Reporter config is not specified` | The reporter is enabled in `Main.reporterImpl` without the `DatabaseReporter` block, the run fails when the reporter is prepared |
| `Nested elements are supported only when using XPath` | The nested elements of `PageElements` with another locator type are skipped |
| `An element named '...' already exists` | A duplicate name in `PageElements` is skipped, the first element is kept |
| `Duplicate step ID: ...` | Two steps of one test have the same identifier, the last one wins in the report |

## A step fails with BROKEN

`BROKEN` means that the action could not be performed, the message of the step is in the report.

| Message of the step | Cause and what to do |
|---------------------|----------------------|
| `The page did not load in the allotted time` | `checkLoadPage` did not find the page identifier, the page is not opened or the preloader is still shown. Check the identifier of the page, the `PreloaderElements` block and `pageLoadTimeout`; `skipPreloaderCheck()` skips the preloader for one step |
| `The current URL does not match the reference one` | The page is opened on another URL. Check `WebDriver.url` and `PageData.urlPath` |
| `Page URL not specified` | The page has no `urlPath` and `WebDriver.url` is empty |
| `Element locator not specified` | The locator of the element is an empty string, often because the arguments of the locator were not passed |
| `The current page is not set` | A deprecated call by the name of an element is used before `openBrowser`, `setPage` or `checkLoadPage` set the page |
| `The element "..." is not set on the page "..."` | The name of the element is not in `PageData.elements` of the current page |
| `The baseline screenshot is missing` | The baseline image of the step is not found, see [Workflow with baseline images](screenshots.md#workflow-with-baseline-images) |
| `The paths to the screenshots are not specified` | `baselineScreenshotDir` or `actualScreenshotDir` is empty |
| `Error comparing screenshots: ...` | An error while the images are read or compared, the message has the details |
| `Database "..." is missing from the config` | The name of the database of `executeSql` is not in `DatabaseList` |
| `SQL query returned no results` | `resultAlias` is set and the query returned no rows |
| `SQL Execution Error: ...` | The query failed, the message has the error of the JDBC driver |
| `User ... is missing from the config` | The name of the user of `importUser` is not in `UserList` |
| `No match found for the pattern "..."` | `getUrlValue` with a pattern did not find the pattern in the URL |
| `Error getting URL: ...` | `getUrlValue` is used on a mobile driver: the current URL is available only on web |
| `Error when clicking on element: ...` and other `Error ...` of an action | The driver failed the operation: the element was not found in `elementTimeout`, the element is covered or the session is not open |
| `Failed to create driver session` | The driver session could not be created: the Selenium server or the Appium server is not available, the capabilities are not accepted |

Notes:

- the message of a step is in the report and in the console, the full stack trace is in the report of a
  failed step;
- a step of a comparison does not stop the test, the other `BROKEN` steps of the `steps` block stop it;
- `Element locator not specified` is usually the result of a missing `locatorArgument`: an element with `%s`
  in the locator needs its arguments in every call, a call without arguments leaves the placeholder and the
  locator is not empty but does not match anything.

## A step fails with FAILED

`FAILED` means that the check of the step did not pass.

| Message of the step | Cause and what to do |
|---------------------|----------------------|
| `The element is missing from the page, although it should be present` | `isExist` did not find the element in `elementTimeout`. Check the locator, the scroll and `waitAtMostMillis` |
| `The element is present on the page, although it should be missing` | `isNotExist` found the element: it is still on the page or it is another element with the same locator |
| `The actual screenshot does not match the baseline` | The difference is larger than `allowableDifference`, the diff image shows the changed pixels. Ignore the dynamic areas or accept the new baseline image |
| `Checking the value of element "..."` with a value that differs | `checkElementValue` read another value. Use `waitForExpectedValue()` for a value that appears later, `regexMode()` for a changing value |
| `The element is disabled, although it was expected to be enabled` / `The element is enabled, although it was expected to be disabled` | `isEnabled` and `isDisabled` found the other state of the element |
| `Checking the input field "..."` with a message about the length, the characters or the pattern | `checkInputField` found that the field cuts the allowed characters, accepts the forbidden ones or does not match the pattern |
| `The alert does not contain the text "..."` / `Alert text "..." does not match expected "..."` | `checkAlertText` found another text of the alert |
| `The current location point is ... m away from the expected location` | The distance between the current and the expected location is larger than `maxDistanceInMeters` |
| `Failed to find window to switch` / `Could not find window to close` | `switchToWindow` or `closeWindow` did not find a window with the URL of the page |
| `The application is not installed on the device` | `isAppInstalled` did not find the application of the capabilities or of `bundleId` |

## The test is aborted by an error

An `Error` is not converted to a step status: the test is aborted at that point, its reporters are finished
and the next test of the run continues.

| Error | Cause and what to do |
|-------|----------------------|
| `NotImplementedError: An operation is not implemented: Not yet implemented` | The action is not implemented by the active driver: `setSelectValue` and `navigateBack` on iOS, `setSelectValue` on Android, the web actions on a mobile driver and the mobile actions on the web driver, see [Limitations and notes](actions.md#limitations-and-notes) |
| `NotImplementedError: Method not implemented for this driver instance` | The action needs an operation of the driver that the driver does not have, for example `getCurrentUrl()` on a mobile driver when `checkLoadPage` fails on a page with `urlPath` |
| `NoDeviceException: No devices available` | No device of the `devices` of the configuration is free: the run waits 30 minutes for a device and fails when none is returned. Check the Appium servers and the number of threads |
| `ClassNotFoundException: Unable to find ...` | The class of the test list of `Main.testSource` is not found: check the value of the parameter and the package of the class |
| `ClassNotFoundException` or `NoSuchMethodException` of a test | A class of `TestList` is not found or has no constructor without parameters |
| `NullPointerException` and other errors of the test code | An error in the code of a test: a page object is not created, a value of the storage is missing. Check the stack trace of the run |

Notes:

- the message of `NotImplementedError` names the method: `An operation is not implemented: ...` for
  `TODO(...)` of the driver, `Method not implemented for this driver instance` for the default method of
  the `Driver` interface;
- `after` is not executed when the test is aborted by an error; the thread of the test is terminated by the
  error and its driver session is not closed: call `closeBrowser` or `closeApp` in `after` and check the
  sessions of the Selenium and Appium servers after such a run.

## Nothing is written to the reports

| Message in the log | Cause and what to do |
|--------------------|----------------------|
| `Failed to create reporter session for '...'` | The class of the reporter is not found or is not a reporter: check the value of `Main.reporterImpl` |
| `Test results will not be saved` | No reporter was created for the test: all the classes of `Main.reporterImpl` are wrong |
| `Reporter session not created` | A step or the metadata of the test was reported outside the session of the reporters: the test is run without the session, or the code calls the reporters directly |
| `Failed to close reporter session for '...'` | The reporter could not finish its file or its transaction, the message has the error |
| `Could not find class '...'` of a reporter | The value of `Main.reporterImpl` is not a class of the module: the names are `reporter.allure.AllureReporter`, `reporter.csv.CsvReporter`, `reporter.database.DatabaseReporter` |

Notes:

- a reporter that is not in `Main.reporterImpl` is not created at all;
- the CSV file and the Allure result file of a test are written when the test ends: a test that is killed by
  the process leaves no file of the test;
- the rows of the database reporter are written when a top-level step of the test is finished.

## Mobile devices

| Message in the log | Cause and what to do |
|--------------------|----------------------|
| `No free devices. Waiting for device.` | All the devices are busy: the test waits for a device to be returned |
| `No free devices appeared within the allotted time` | The wait of 30 minutes is over, the test fails with `No devices available` |
| `Device imported: '...'` / `Device returned: '...'` | The device is taken and returned by the pool, the messages are informational |
| `Device added to blocklist: '...'` | The device could not start a session twice in a row: it is excluded from the pool for the rest of the run. Check the Appium server of the device and the capabilities |
| `The 'buttonLabel' parameter is not supported on Android` | `acceptAlert` or `dismissAlert` is called with a button label on Android: the label is ignored |
| `The software keyboard cannot be hidden` | The keyboard cannot be hidden on the device, the message is informational |

Notes:

- the number of the devices of the configuration is the limit of the parallel tests on mobile: set
  `Main.threads` not larger than the number of devices;
- the application of the tests is taken from the capabilities of the device, see
  [AppiumDriver](config_example.md#appiumdriver);
- a screen of a device with another size gives other screenshots: keep a separate directory of the baseline
  images for the device or for the screen size.

## Screenshots and comparison

| Message in the log | Cause and what to do |
|--------------------|----------------------|
| `Failed to encode the error screenshot of step ... as JPEG: ... The screenshot is encoded as PNG` | The format of the error screenshot could not be encoded, the screenshot is stored as PNG |
| `Failed to encode the error screenshot of step ... as PNG: ... The step is saved without a screenshot` | The screenshot could not be encoded at all, the step has no screenshot |
| `Failed to take a screenshot of the error: ...` | The error screenshot could not be taken, usually because the session is not open any more |
| `Value ... of the parameter errorScreenshotQuality is out of range` | The quality is clamped to 10-100 |

Notes:

- the error screenshot of a failed step is taken when `Screenshot.takeScreenshotOnError` is enabled;
- the comparison images are always PNG, the settings of the error screenshots do not change them.

## Logs

- the console log is controlled by `Main.consoleLogLevel`: `DEBUG`, `INFO`, `WARN` or `ERROR`;
- the lines of the steps are written always, the level changes only the lines of the framework;
- the identifier of the thread at the beginning of a line shows which test wrote the message: the tests run
  in parallel;
- `Program arguments:` at the start of the run is the list of the arguments of the run;
- `Tests to run: <X> (total: <T>, filtered out: <Y>, disabled: <Z>)` is the summary of the suite: `X` tests
  start, `T` is the number of the tests after the `-tests` argument, `Y` is the number of the tests the
  metadata filters left out and `Z` is the number of the tests with `@DisabledTest`, so `X + Y + Z = T`;
  a name of the `-tests` argument that does not match any test of the list is skipped, so the number may be
  smaller than expected;
- `Disabled tests (<Z>):` and the lines `- <id>: <reason>` list the tests with `@DisabledTest` and their
  reasons: those tests are neither created nor started.
