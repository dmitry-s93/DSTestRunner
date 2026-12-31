**English** | [Русский](../ru/actions.md)

# Available Actions

An action is a function that performs one operation in the browser or on the mobile device and returns an
`ActionData` result. Actions are called inside the steps of a test:

```kotlin
step("01", click(loginPage.loginButton))
step("02", checkLoadPage(inventoryPage) {
    takeScreenshot {
        ignoreElement(inventoryPage.burgerMenuButton)
    }
})
```

The action name, its parameters and the result are written to the steps of the report, so every step shows
what was done, with which arguments and with which status.

## Contents

- [How to read this page](#how-to-read-this-page)
- [Writing steps](#writing-steps)
- [Locators](#locators)
- [Sessions and applications](#sessions-and-applications)
- [Navigation and pages](#navigation-and-pages)
- [Element actions](#element-actions)
- [Element checks](#element-checks)
- [Data, storage and SQL](#data-storage-and-sql)
- [JavaScript](#javascript)
- [Device, location and network](#device-location-and-network)
- [Alerts](#alerts)
- [Utility actions](#utility-actions)
- [Action parameters](#action-parameters)
- [Limitations and notes](#limitations-and-notes)
- [Deprecated overloads](#deprecated-overloads)
- [Detailed action pages](#detailed-action-pages)

## How to read this page

Actions are grouped by purpose. The columns of the tables mean the following:

- **Web** — the action is implemented by the `driver.web.WebDriver` driver;
- **Android** — the action is implemented by the `driver.mobile.AndroidAppiumDriver` driver;
- **iOS** — the action is implemented by the `driver.mobile.IOSAppiumDriver` driver.

The meaning of the marks:

| Mark | Meaning |
|------|---------|
| ✅ | The action is supported on this platform |
| ❌ | The action is not applicable to this platform: the driver does not implement it, the consequence is described in [Limitations and notes](#limitations-and-notes) |
| ⚠️ | The action is supported, but with a restriction, see [Limitations and notes](#limitations-and-notes) |

Every action name in the tables is a link to a page with the signature, the parameters and usage examples:
[Detailed action pages](#detailed-action-pages). The parameters of all actions are also collected in one
table: [Action parameters](#action-parameters).

Every action is a function in one of three packages of the `core` module:

| Package | Actions |
|---------|---------|
| `action.actions` | Actions that work on all platforms: `click`, `setFieldValue`, `checkLoadPage`, `waitTime` and others |
| `action.actions.web` | Actions of web browsers: `openBrowser`, `setPage`, `switchToWindow`, `executeJavaScript` and others |
| `action.actions.mobile` | Actions of mobile applications: `openApp`, `swipeElement`, `setLocation`, `acceptAlert` and others |

## Writing steps

An action is called with an `Element`, a `Page` or plain values as arguments. Most actions also accept an
optional block of parameters:

```kotlin
step("01", setFieldValue(loginPage.usernameEdit, standardUser.login))
step("02", setFieldValue(loginPage.usernameEdit, standardUser.login) {
    sequenceMode()
    hideKeyboard = false
})
```

Rules that apply to all actions:

- the `step("<step_id>", <action>)` call executes the action immediately and passes its result to the
  reporters; a failed required step stops the test, an optional step (`optional = true`) does not;
- an action returns `PASSED` when the operation is done, `FAILED` when the check did not pass (an element
  is missing, a value does not match) and `BROKEN` when the operation itself could not be performed (an
  exception in the driver, an empty locator, a locator type not supported by the driver);
- an operation that the driver does not implement at all throws `NotImplementedError`, which is an `Error`
  and not an `Exception`: such a call is not converted to `BROKEN`, it aborts the test, see
  [Limitations and notes](#limitations-and-notes);
- if `Screenshot.takeScreenshotOnError` is enabled, a `FAILED` or `BROKEN` action attaches an error
  screenshot, its format is set by `Screenshot.errorScreenshotFormat`;
- the value of an `Element.displayName` is used in the default name of the step;
- a placeholder from the test storage such as `{Login}` is replaced in the values of the action parameters
  (`setFieldValue`, `checkElementValue`, `setSelectValue`, `executeSql`, `executeJavaScript`, `setPage`,
  `uploadFile`, `locatorArgument`) and is **not** replaced in the locator string of an `Element`; to
  substitute a stored value into a locator, pass it through `locatorArgument("{Login}")`;
- the locator of an element is formatted with `String.format` before the search, so a percent sign in a
  locator must be doubled: `//div[contains(.,'50%%')]`;
- a `Page` passed to `openBrowser`, `setPage` or `checkLoadPage` becomes the current page of the test and
  defines the element names available for the deprecated string based calls; `switchToWindow` and
  `closeWindow` only use the URL of the page and do not change the current page.

## Locators

An element is described by `test.page.Element(Locator(...), displayName = "...")`. The locator type is set
by `test.element.LocatorType`; when the type is not specified, XPath is used.

| Locator type | Web | Android | iOS |
|--------------|:---:|:-------:|:---:|
| `LocatorType.XPATH` (also the default) | ✅ | ✅ | ✅ |
| `LocatorType.CSS_SELECTOR` | ✅ | ❌ | ❌ |
| `LocatorType.CLASS_NAME` | ✅ | ✅ | ✅ |
| `LocatorType.ID` | ✅ | ✅ | ✅ |
| `LocatorType.ACCESSIBILITY_ID` | ❌ | ✅ | ✅ |
| `LocatorType.ANDROID_UI_AUTOMATOR` | ❌ | ✅ | ❌ |
| `LocatorType.ANDROID_CLASS_CHAIN` | ❌ | ✅ | ❌ |
| `LocatorType.ANDROID_PREDICATE_STRING` | ❌ | ✅ | ❌ |
| `LocatorType.IOS_CLASS_CHAIN` | ❌ | ❌ | ✅ |
| `LocatorType.IOS_PREDICATE_STRING` | ❌ | ❌ | ✅ |

A locator type that is not supported by the active driver raises `UnsupportedOperationException` inside the
action, so the step becomes `BROKEN`.

What the value of a locator is, by type:

| Type | Value of the locator |
|------|----------------------|
| `XPATH` | An XPath expression, for example `//button[@id='login']` |
| `CSS_SELECTOR` | A CSS selector, for example `#login-form input[name='login']` |
| `CLASS_NAME` | The name of the CSS class on web, the name of the Android class or the `XCUIElementType` of iOS, for example `android.widget.TextView` |
| `ID` | The `id` attribute on web, the `resource-id` on Android, the `name` of an element on iOS, for example `com.example.app:id/login` |
| `ACCESSIBILITY_ID` | The accessibility identifier of the element |
| `ANDROID_UI_AUTOMATOR` | An Android UI Automator expression, for example `new UiSelector().text("Login")` |
| `ANDROID_CLASS_CHAIN` | An Android class chain expression, for example ``**/android.widget.TextView[`text == "Login"`]`` |
| `ANDROID_PREDICATE_STRING` | An Android predicate string, for example `text == "Login"` |
| `IOS_CLASS_CHAIN` | An iOS class chain expression, for example ``**/XCUIElementTypeButton[`label == "Login"`]`` |
| `IOS_PREDICATE_STRING` | An iOS predicate string, for example `type == 'XCUIElementTypeButton' AND label == 'Login'` |

Examples of elements with the different types of locators are in
[writing_tests.md](writing_tests.md#locators).

`Locator(value, type, ignoreVisibility = true)` allows an element to be found even when it is not displayed:
for such a locator the web and iOS drivers skip the visibility check; the Android driver ignores the
flag, because its search does not check the visibility of elements.

An `Element` may also carry the parameters used by the `checkInputField` action: `maxSize`, `allowedChars`
and `pattern`. An `Element` with a `%s` placeholder in the locator is used together with the
`locatorArgument(...)` parameter of an action:

```kotlin
val fieldByName = Element(Locator("//*[@text='%s']"), displayName = "Field by name")

step("01", click(fieldByName) {
    locatorArgument("{FieldName}")
})
```

## Sessions and applications

| Action | Description | Web | Android | iOS |
|--------|-------------|:---:|:-------:|:---:|
| [openBrowser](actions/open_browser.md) | Starts the driver session and opens the browser on the specified page | ✅ | ❌ | ❌ |
| [closeBrowser](actions/close_browser.md) | Closes the browser and ends the driver session | ✅ | ❌ | ❌ |
| [openApp](actions/open_app.md) | Starts the driver session and opens the mobile application | ❌ | ✅ | ✅ |
| [closeApp](actions/close_app.md) | Closes the mobile application and ends the driver session | ❌ | ✅ | ✅ |
| [installApp](actions/install_app.md) | Installs the application | ❌ | ✅ | ✅ |
| [activateApp](actions/activate_app.md) | Activates the application | ❌ | ✅ | ✅ |
| [terminateApp](actions/terminate_app.md) | Terminates the application | ❌ | ✅ | ✅ |
| [removeApp](actions/remove_app.md) | Removes the application | ❌ | ✅ | ✅ |
| [isAppInstalled](actions/is_app_installed.md) | Checks that the application is installed | ❌ | ✅ | ✅ |

Notes:

- the driver of the session is created from the `Main.driverImpl` parameter of the configuration, an open
  session found by `openBrowser` or `openApp` is closed first;
- `openBrowser` opens the page passed to it, so it is usually the first step of `before`;
- `closeBrowser` and `closeApp` end the driver session: the browser is closed and the device is returned to
  the pool of the `DeviceFactory`; a session that is not closed by these actions stays open until the same
  thread starts the next test, so `closeBrowser` and `closeApp` belong to `after`;
- `installApp` installs the application from the `appium:app` capability when no `appPath` is passed;
  `activateApp`, `terminateApp`, `removeApp` and `isAppInstalled` use the `appium:appPackage` capability on
  Android and `appium:bundleId` on iOS when no `bundleId` is passed.

## Navigation and pages

| Action | Description | Web | Android | iOS |
|--------|-------------|:---:|:-------:|:---:|
| [setPage](actions/set_page.md) | Goes to the specified page and makes it the current page | ✅ | ❌ | ❌ |
| [checkLoadPage](actions/check_load_page.md) | Checks that the specified page has loaded: the URL (web), the page identifier and the preloader | ✅ | ✅ | ✅ |
| [navigateBack](actions/navigate_back.md) | Goes back | ✅ | ✅ | ❌ |
| [switchToWindow](actions/switch_to_window.md) | Switches to the first other window or to the window with the specified page | ✅ | ❌ | ❌ |
| [closeWindow](actions/close_window.md) | Closes the active window or the window with the specified page | ✅ | ❌ | ❌ |
| [getUrlValue](actions/get_url_value.md) | Gets the current URL of the browser and saves it to the test storage | ✅ | ❌ | ❌ |

Notes:

- `checkLoadPage` waits up to `WebDriver.pageLoadTimeout` (web) or `AppiumDriver.pageLoadTimeout` (mobile)
  until the page identifier is found and the elements of the `PreloaderElements` block are not displayed;
  on web the URL of the current page must also start with the URL of the page; on mobile the search of the
  identifier starts to scroll the screen when the page does not load in a few seconds;
- `checkLoadPage` is the action that takes page screenshots: `takeScreenshot { }` inside the step saves a
  screenshot and compares it with the baseline image, see [Screenshots](../../README.md#screenshots);
- `skipPreloaderCheck()` inside `checkLoadPage` ignores the preloader elements for this step;
- `navigateBack` is not implemented in the iOS driver, see [Limitations and notes](#limitations-and-notes).

## Element actions

| Action | Description | Web | Android | iOS |
|--------|-------------|:---:|:-------:|:---:|
| [click](actions/click.md) | Clicks on an element | ✅ | ✅ | ✅ |
| [setFieldValue](actions/set_field_value.md) | Enters a value into an input field | ✅ | ✅ | ⚠️ |
| [setSelectValue](actions/set_select_value.md) | Selects the value with the visible text from the dropdown list | ✅ | ❌ | ❌ |
| [uploadFile](actions/upload_file.md) | Uploads a file to the file upload field | ✅ | ❌ | ❌ |
| [hoverOverElement](actions/hover_over_element.md) | Moves the cursor over an element | ✅ | ❌ | ❌ |
| [swipeElement](actions/swipe_element.md) | Swipes an element in the specified direction | ❌ | ✅ | ✅ |
| [performTouchAction](actions/perform_touch_action.md) | Performs a sequence of touch actions on an element | ✅ | ✅ | ✅ |

Notes:

- `setFieldValue` clears the field first, then enters the value; `sequenceMode()` enters the value
  character by character with a delay, `hideKeyboard = false` keeps the keyboard open on mobile; the iOS
  driver ignores `sequenceMode()`;
- `hoverOverElement` is implemented only by the web driver;
- `swipeElement` uses the `Direction` enum: `Direction.UP`, `Direction.DOWN`, `Direction.LEFT`,
  `Direction.RIGHT`;
- `performTouchAction` builds a pointer sequence on the element with `pointer()` and `addAction(...)`:
  `pause(millis)`, `down()`, `up()`, `move(x, y, millis)`, `click(x, y)`,
  `clickAndMove(startX, startY, endX, endY, millis)`, `longPress(x, y, millis)`. Coordinates are relative
  to the center of the element; on iOS they are divided by the screen scale of the device.

## Element checks

| Action | Description | Web | Android | iOS |
|--------|-------------|:---:|:-------:|:---:|
| [isExist](actions/is_exist.md) | Checks for the presence of an element, the step fails if the element is not found | ✅ | ✅ | ✅ |
| [isNotExist](actions/is_not_exist.md) | Checks for the absence of an element, the step passes if the element is not found | ✅ | ✅ | ✅ |
| [isEnabled](actions/is_enabled.md) | Checks that the element is enabled | ✅ | ✅ | ✅ |
| [isDisabled](actions/is_disabled.md) | Checks that the element is disabled | ✅ | ✅ | ✅ |
| [checkElementValue](actions/check_element_value.md) | Checks that the value of an element matches the expected value | ✅ | ✅ | ✅ |
| [checkInputField](actions/check_input_field.md) | Checks an input field: the maximum size, the allowed characters and the pattern | ✅ | ✅ | ✅ |

Notes:

- `isExist` and `isNotExist` wait up to `elementTimeout` (or `waitAtMostMillis`) for the element to appear
  or to disappear; the scroll search is turned on by default on web and Android and is turned off by
  default on iOS, the `scrollToFindElement` parameter overrides this;
- `checkElementValue` compares the text of an element; `waitForExpectedValue()` waits up to `elementTimeout`
  for the expected value, `regexMode()` compares the value with a regular expression;
- `checkInputField` generates values with a regular expression generator: it checks that a value longer
  than `maxSize` is cut to `maxSize`, that the field accepts all the allowed characters (`allowedChars`) and
  rejects other characters, and that the value matches the `pattern`; the values are taken from the
  parameters of the action or from the `Element` (`maxSize`, `allowedChars`, `pattern`);
  `doNotCheckAllowedChars()` skips the check of the allowed characters, a field without `allowedChars` is
  checked with any characters;
- the `checkInputField` action changes the content of the field, so it is usually called before the other
  checks of the same field.

## Data, storage and SQL

| Action | Description | Web | Android | iOS |
|--------|-------------|:---:|:-------:|:---:|
| [importUser](actions/import_user.md) | Imports the user from the `UserList` block into the test storage | ✅ | ✅ | ✅ |
| [setValueToStorage](actions/set_value_to_storage.md) | Saves a value or the value of an element to the test storage | ✅ | ✅ | ✅ |
| [executeSql](actions/execute_sql.md) | Executes an SQL query on a database of the `DatabaseList` block | ✅ | ✅ | ✅ |

Notes:

- the test storage is a set of `name -> value` pairs of the current test; values are saved with
  `setValueToStorage`, `importUser`, `executeSql` and `getUrlValue` and are available in the following steps
  as `{name}` placeholders;
- `setValueToStorage` requires a value or an element: `setValueToStorage("Name", "value")` saves the value,
  `setValueToStorage("Name", element)` saves the text of the element, `attributeName` saves the value of the
  attribute instead of the text;
- `executeSql` with `resultAlias` saves the first column of the first row of the query result; the SQL query
  can be set by the `sql` parameter or by the `sqlFile` parameter, a file with a query is read from the
  `sql/` directory of the resources;
- `executeSql` opens a new connection for every call using the `url`, `username` and `password` of the
  database from the `DatabaseList` block of the configuration, a database whose name is not in the block
  fails the step.

## JavaScript

| Action | Description | Web | Android | iOS |
|--------|-------------|:---:|:-------:|:---:|
| [executeJavaScript](actions/execute_javascript.md) | Executes a JavaScript script on the current page | ✅ | ❌ | ❌ |

Notes:

- the script is set by the `script` parameter or by the `jsFile` parameter, a file with a script is read from
  the `js/` directory of the resources;
- the parameters of a file script are replaced with `jsFileParameter("name", "value")`, a script without a
  file is processed by the test storage placeholders; the result of the script is not returned to the test.

## Device, location and network

| Action | Description | Web | Android | iOS |
|--------|-------------|:---:|:-------:|:---:|
| [setLocation](actions/set_location.md) | Sets the location of the device | ❌ | ✅ | ✅ |
| [checkLocation](actions/check_location.md) | Checks the current location of the device | ❌ | ✅ | ✅ |
| [disableDataConnection](actions/disable_data_connection.md) | Disables the mobile data connection | ❌ | ✅ | ❌ |
| [enableDataConnection](actions/enable_data_connection.md) | Enables the mobile data connection | ❌ | ✅ | ❌ |
| [setNetworkSpeed](actions/set_network_speed.md) | Sets the network throughput mode of the device | ❌ | ✅ | ❌ |

Notes:

- `setLocation` and `checkLocation` take the latitude and the longitude as decimal degrees;
- `checkLocation` waits up to 10 seconds until the distance between the current and the expected location is
  not greater than `maxDistanceInMeters` (10 meters by default), the distance is calculated by the
  haversine formula;
- `disableDataConnection`, `enableDataConnection` and `setNetworkSpeed` are implemented only by the Android
  driver.

## Alerts

| Action | Description | Web | Android | iOS |
|--------|-------------|:---:|:-------:|:---:|
| [checkAlertText](actions/check_alert_text.md) | Checks the text of the alert | ❌ | ✅ | ✅ |
| [acceptAlert](actions/accept_alert.md) | Accepts the alert | ❌ | ⚠️ | ✅ |
| [dismissAlert](actions/dismiss_alert.md) | Dismisses the alert | ❌ | ⚠️ | ✅ |

Notes:

- `checkAlertText` checks that the alert text contains the specified text, the `fullMatch` parameter requires
  the text to be equal to the specified one;
- `acceptAlert` and `dismissAlert` accept the `buttonLabel` parameter to press the button with the specified
  label; the parameter is supported only on iOS, on Android it is ignored with a warning in the log;
- the alert is waited up to `pageLoadTimeout`; an alert that did not appear makes the step `BROKEN` with
  the error of the driver.

## Utility actions

| Action | Description | Web | Android | iOS |
|--------|-------------|:---:|:-------:|:---:|
| [waitTime](actions/wait_time.md) | Waits for the specified time in milliseconds | ✅ | ✅ | ✅ |

## Action parameters

The table lists the parameters of the action blocks, the variables of the actions and the functions that
change the behaviour of an action. A parameter that is not set keeps its default value.

| Action | Parameter | Default | Description |
|--------|-----------|---------|-------------|
| `click`, `checkElementValue`, `checkInputField`, `setFieldValue`, `setSelectValue`, `uploadFile`, `hoverOverElement`, `isEnabled`, `isDisabled`, `isExist`, `isNotExist`, `swipeElement`, `performTouchAction`, `setValueToStorage` | `locatorArgument(value)` | — | Substitutes the value into the next `%s` placeholder of the locator in the order the arguments are passed; the value is processed by the test storage placeholders |
| `click`, `checkElementValue`, `isExist`, `isNotExist` | `scrollToFindElement` | `true` | Defines whether the element is searched by scrolling the page or the screen |
| `isExist`, `isNotExist` | `scrollToFindElement` (iOS) | `false` | On iOS the screen is not scrolled unless `scrollToFindElement = true` is set |
| `isExist`, `isNotExist` | `waitAtMostMillis` | `elementTimeout` | Time to wait for the element; `0` performs a single check without waiting |
| `setFieldValue` | `sequenceMode()` | off | Enters the value character by character with a delay; ignored on iOS |
| `setFieldValue` | `hideKeyboard` | `true` | Hides the keyboard after entering the value on mobile |
| `checkElementValue` | `waitForExpectedValue()` | off | Waits up to `elementTimeout` for the expected value |
| `checkElementValue` | `regexMode()` | off | Compares the value with the expected value as a regular expression |
| `checkInputField` | `maxSize` | `Element.maxSize` | Maximum length of the field |
| `checkInputField` | `allowedChars` | `Element.allowedChars` | Characters allowed in the field, a regular expression character class body |
| `checkInputField` | `pattern` | `Element.pattern` | Pattern that the value of the field must match |
| `checkInputField` | `doNotCheckAllowedChars()` | off | Skips the check of the allowed characters |
| `checkLoadPage` | `skipPreloaderCheck()` | off | Ignores the preloader elements when the page is checked |
| `checkLoadPage` | `takeScreenshot { }` | screenshot is not taken | Takes a screenshot of the page and compares it with the baseline image |
| `checkLoadPage` | `longScreenshot` (in `takeScreenshot`) | `true` | Takes a full page or full screen screenshot instead of the viewport |
| `checkLoadPage` | `elementScreenshot(element, vararg locatorArguments)` (in `takeScreenshot`) | — | Takes a screenshot of the specified element |
| `checkLoadPage` | `ignoreElement(element, vararg locatorArguments)` / `ignoreElement(rectangle)` (in `takeScreenshot`) | — | Makes the specified element or rectangle ignored in the comparison |
| `executeSql` | `sql` | — | SQL query text |
| `executeSql` | `sqlFile` | — | Name of a file with the SQL query in the `sql/` directory of the resources |
| `executeSql` | `sqlFileParameter(param, value)` | — | Substitutes the value into the `{param}` placeholder of the SQL file |
| `executeSql` | `resultAlias` | — | Name of the test storage variable for the result of the query |
| `executeJavaScript` | `script` | — | Text of the JavaScript script |
| `executeJavaScript` | `jsFile` | — | Name of a file with the script in the `js/` directory of the resources |
| `executeJavaScript` | `jsFileParameter(param, value)` | — | Substitutes the value into the `{param}` placeholder of the script file |
| `setPage` | `pageUrl` | URL of the page from `PageData` | URL to open instead of the URL of the page |
| `setPage` | `addUrlParameter(param, value)` | — | Adds a query parameter to the page URL |
| `setPage` | `setUrlArgument(arg, value)` | — | Substitutes the value into the `{arg}` argument of the page URL |
| `getUrlValue` | `pattern` | — | Regular expression applied to the URL; the first group is saved when the expression has groups, the whole match otherwise |
| `checkAlertText` | `fullMatch` | `false` | Requires the alert text to be equal to the specified text instead of containing it |
| `checkLocation` | `maxDistanceInMeters` | `10.0` | Allowed distance between the current and the expected location in meters |
| `installApp` | `appPath` | `appium:app` capability | Path to the application to install |
| `activateApp`, `terminateApp`, `removeApp`, `isAppInstalled` | `bundleId` | `appium:appPackage` (Android) or `appium:bundleId` (iOS) | Identifier of the application |
| `acceptAlert`, `dismissAlert` | `buttonLabel` | — | Label of the button to press, iOS only |

### Step parameters

An action reports the parameters of its step. The values keep their own types and are converted to the
strings of the report in one place, before the step is reported: a string is written as it is, a number and
a boolean by `toString`, an enumeration constant by its name, a collection as a JSON array and a structure
as a JSON object. A value that is `null` and an empty collection are not written at all, so the report has
no key whose value is empty.

| Key | Type of the value | Actions | Description |
|-----|-------------------|---------|-------------|
| `elementName` | string | element actions, `setValueToStorage` | Display name of the element; `setValueToStorage` writes it only when the element is set |
| `elementLocator` | string | element actions, `setValueToStorage` | Locator of the element with the arguments of the locator substituted; `setValueToStorage` writes it only when the element is set and the locator is resolved |
| `elementValue` | string | `checkElementValue` | Value of the element that was read |
| `expectedValue` | string | `checkElementValue` | Expected value; written when it differs from the value of the element |
| `waitForExpectedValue` | boolean | `checkElementValue` | Written always, `false` included |
| `regexMode` | boolean | `checkElementValue` | Written only when the mode is on |
| `maxSize` | number | `checkInputField` | Maximum length of the field |
| `pattern` | string | `checkInputField` | Pattern of the value of the field |
| `allowedCharsPattern` | string | `checkInputField` | Characters allowed in the field; written when the default class `.` is not used |
| `doNotCheckAllowedChars` | boolean | `checkInputField` | Written only when the check is off |
| `waitAtMostMillis` | number | `isExist`, `isNotExist` | Time to wait for the element |
| `value` | string | `setFieldValue`, `setSelectValue`, `setValueToStorage` | Value that is entered or saved |
| `sequenceMode` | boolean | `setFieldValue` | Written always, `false` included |
| `file` | string | `uploadFile` | Path to the file to upload |
| `direction` | enumeration name | `swipeElement` | `UP`, `DOWN`, `LEFT` or `RIGHT` |
| `name` | string | `setValueToStorage` | Name of the variable of the test storage |
| `attributeName` | string | `setValueToStorage` | Name of the attribute of the element |
| `millis` | number | `waitTime` | Time to wait in milliseconds |
| `pageName` | string | `checkLoadPage`, `openBrowser`, `setPage`, `closeWindow`, `switchToWindow` | Name of the page |
| `pageUrl` | string | the same actions | URL of the page |
| `pageIdentifier` | string | `checkLoadPage` | Locator of the identifier of the page; not written when the page has no identifier |
| `ignoredElements` | JSON array of strings | `checkLoadPage` | Locators of the elements ignored in the screenshot |
| `ignoredRectangles` | JSON array of objects | `checkLoadPage` | Rectangles ignored in the screenshot, each with the fields `x`, `y`, `width` and `height` |
| `screenshotAreas` | JSON array of strings | `checkLoadPage` | Locators of the areas of the screenshot |
| `database` | string | `executeSql` | Name of the database from the configuration |
| `sql` | string | `executeSql` | SQL query that was executed |
| `result` | string | `executeSql` | Result of the query |
| `updateCount` | number | `executeSql` | Number of the rows that the query changed; not written for `-1` |
| `script` | string | `executeJavaScript` | JavaScript script that was executed |
| `url` | string | `getUrlValue` | Current URL of the browser |
| `alias` | string | `getUrlValue` | Name of the variable of the test storage |
| `latitude`, `longitude` | number | `setLocation` | Location to set |
| `expectedLatitude`, `expectedLongitude` | number | `checkLocation` | Expected location |
| `currentLatitude`, `currentLongitude` | number | `checkLocation` | Location of the device |
| `distanceBetweenPoints` | number | `checkLocation` | Distance between the current and the expected location in meters |
| `maxDistanceInMeters` | number | `checkLocation` | Allowed distance in meters |
| `text` | string | `checkAlertText` | Expected text of the alert |
| `alertText` | string | `checkAlertText` | Text of the alert that was read |
| `buttonLabel` | string | `acceptAlert`, `dismissAlert` | Label of the button to press |
| `appPath` | string | `installApp` | Path to the application |
| `bundleId` | string | `activateApp`, `terminateApp`, `removeApp`, `isAppInstalled` | Identifier of the application |
| `networkSpeed` | enumeration name | `setNetworkSpeed` | Constant of `NetworkSpeed` |
| `user` | string | `importUser` | Name of the user from the configuration |

`importUser` also writes every field of the user under the name of the field with the prefix of the action,
`"${prefix}_${fieldName}"`, and `executeSql` and `executeJavaScript` write the parameters of the file under
the keys that the user sets in `sqlFileParameter` and `jsFileParameter`. The keys that the user sets are not
renamed.

## Limitations and notes

- a call of an action that the active driver does not implement ends the test with `NotImplementedError`:
  the error is printed by the thread of the test and the remaining tests of the run continue. Such actions
  are `setSelectValue` and `navigateBack` on iOS, `setSelectValue` on Android, the web actions
  `executeJavaScript`, `hoverOverElement`, `uploadFile`, `switchToWindow`, `closeWindow`, `setPage` and
  `getUrlValue` on mobile drivers, the mobile actions `swipeElement`, `setLocation`, `checkLocation`,
  `checkAlertText`, `acceptAlert`, `dismissAlert`, `installApp`, `activateApp`, `terminateApp`, `removeApp`
  and `isAppInstalled` on the web driver, and `disableDataConnection`, `enableDataConnection` and
  `setNetworkSpeed` on iOS;
- a locator type that the active driver does not support, for example `CSS_SELECTOR` on Android, raises
  `UnsupportedOperationException` inside the action, so such a step becomes `BROKEN`;
- the element search on Android and iOS scrolls the screen to the element when the scroll search is
  enabled, this may change the position of the screen;
- the `isExist` and `isNotExist` actions wait for the element up to `elementTimeout` by default, so a
  negative check of an absent element takes the whole timeout unless `waitAtMostMillis = 0` is set;
- string based calls such as `click("LoginButton")` are deprecated, see
  [Deprecated overloads](#deprecated-overloads).

## Deprecated overloads

Actions that accept an element can also be called with the name of an element of the current page. Such
overloads are marked `@Deprecated` and are kept for compatibility; the `Element` based calls are recommended:

```kotlin
step("01", click("LoginButton"))          // deprecated
step("01", click(loginPage.loginButton))  // recommended
```

The deprecated overloads are:

| Deprecated call | Replacement |
|-----------------|-------------|
| `click(elementName)`, `setFieldValue(elementName, value)`, `setSelectValue(elementName, value)`, `uploadFile(elementName, filePath)`, `hoverOverElement(elementName)`, `swipeElement(elementName, direction)`, `performTouchAction(elementName)`, `isExist(elementName)`, `isNotExist(elementName)`, `isEnabled(elementName)`, `isDisabled(elementName)`, `checkElementValue(elementName, expectedValue)`, `checkInputField(elementName)` | The same action with an `Element` object |
| `openBrowser(pageData)`, `setPage(pageData)`, `switchToWindow(pageData)`, `checkLoadPage(pageData)` | The same action with a `Page` object |
| `elementScreenshot(elementName, vararg locatorArguments)`, `ignoreElement(elementName, vararg locatorArguments)` in `takeScreenshot` | The same functions with an `Element` object |

## Detailed action pages

Every action has a page with the description of the parameters and usage examples:

| Action | Page |
|--------|------|
| openBrowser | [actions/open_browser.md](actions/open_browser.md) |
| closeBrowser | [actions/close_browser.md](actions/close_browser.md) |
| openApp | [actions/open_app.md](actions/open_app.md) |
| closeApp | [actions/close_app.md](actions/close_app.md) |
| installApp | [actions/install_app.md](actions/install_app.md) |
| activateApp | [actions/activate_app.md](actions/activate_app.md) |
| terminateApp | [actions/terminate_app.md](actions/terminate_app.md) |
| removeApp | [actions/remove_app.md](actions/remove_app.md) |
| isAppInstalled | [actions/is_app_installed.md](actions/is_app_installed.md) |
| setPage | [actions/set_page.md](actions/set_page.md) |
| checkLoadPage | [actions/check_load_page.md](actions/check_load_page.md) |
| navigateBack | [actions/navigate_back.md](actions/navigate_back.md) |
| switchToWindow | [actions/switch_to_window.md](actions/switch_to_window.md) |
| closeWindow | [actions/close_window.md](actions/close_window.md) |
| getUrlValue | [actions/get_url_value.md](actions/get_url_value.md) |
| click | [actions/click.md](actions/click.md) |
| setFieldValue | [actions/set_field_value.md](actions/set_field_value.md) |
| setSelectValue | [actions/set_select_value.md](actions/set_select_value.md) |
| uploadFile | [actions/upload_file.md](actions/upload_file.md) |
| hoverOverElement | [actions/hover_over_element.md](actions/hover_over_element.md) |
| swipeElement | [actions/swipe_element.md](actions/swipe_element.md) |
| performTouchAction | [actions/perform_touch_action.md](actions/perform_touch_action.md) |
| isExist | [actions/is_exist.md](actions/is_exist.md) |
| isNotExist | [actions/is_not_exist.md](actions/is_not_exist.md) |
| isEnabled | [actions/is_enabled.md](actions/is_enabled.md) |
| isDisabled | [actions/is_disabled.md](actions/is_disabled.md) |
| checkElementValue | [actions/check_element_value.md](actions/check_element_value.md) |
| checkInputField | [actions/check_input_field.md](actions/check_input_field.md) |
| importUser | [actions/import_user.md](actions/import_user.md) |
| setValueToStorage | [actions/set_value_to_storage.md](actions/set_value_to_storage.md) |
| executeSql | [actions/execute_sql.md](actions/execute_sql.md) |
| executeJavaScript | [actions/execute_javascript.md](actions/execute_javascript.md) |
| setLocation | [actions/set_location.md](actions/set_location.md) |
| checkLocation | [actions/check_location.md](actions/check_location.md) |
| disableDataConnection | [actions/disable_data_connection.md](actions/disable_data_connection.md) |
| enableDataConnection | [actions/enable_data_connection.md](actions/enable_data_connection.md) |
| setNetworkSpeed | [actions/set_network_speed.md](actions/set_network_speed.md) |
| checkAlertText | [actions/check_alert_text.md](actions/check_alert_text.md) |
| acceptAlert | [actions/accept_alert.md](actions/accept_alert.md) |
| dismissAlert | [actions/dismiss_alert.md](actions/dismiss_alert.md) |
| waitTime | [actions/wait_time.md](actions/wait_time.md) |
