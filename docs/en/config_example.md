**English** | [Русский](../ru/config_example.md)

# Configuration

The runner is configured by a JSON file that is read from the classpath (the resources of the module with
the tests). Every block of the file is optional, but a block that is required for the selected driver must
be present: `WebDriver` for `driver.web.WebDriver` and `AppiumDriver` for `driver.mobile.*`.

## Contents

- [Loading the configuration](#loading-the-configuration)
- [Minimal configuration](#minimal-configuration)
- [Main](#main)
- [WebDriver](#webdriver)
- [AppiumDriver](#appiumdriver)
- [Browser options](#browser-options)
- [Screenshot](#screenshot)
- [Screenshot files and directories](#screenshot-files-and-directories)
- [Error screenshot format and quality](#error-screenshot-format-and-quality)
- [PreloaderElements](#preloaderelements)
- [DatabaseList](#databaselist)
- [UserList](#userlist)
- [Reporters](#reporters)
- [Full examples](#full-examples)
- [Deprecated `Screenshot` parameters](#deprecated-screenshot-parameters)

## Loading the configuration

- the file name is passed by the `-configuration` argument of the run:
  `./gradlew :example-web-tests:run --args="-configuration=configuration.json"`; without the argument
  `configuration.json` is used;
- the file is a resource on the classpath, so it is placed in `src/main/resources` of the module with the
  tests; a path of the file system is not supported;
- unknown blocks and parameters are ignored, a missing optional parameter takes its default value;
- an absent block leaves the list or the map of the corresponding settings empty, for example an absent
  `UserList` or `PreloaderElements` means that no users or preloaders are registered;
- files that are referenced from the configuration (`executeJavaScriptBeforeScreenshot` and
  `executeJavaScriptAfterScreenshot`) must exist in the resources, otherwise the configuration is not read
  and the run does not start.

## Minimal configuration

The smallest configuration for web tests, it uses the default values of the other parameters:

```json
{
  "Main": {
    "name": "WebTest",
    "threads": 2,
    "driverImpl": "driver.web.WebDriver",
    "reporterImpl": "reporter.allure.AllureReporter",
    "testSource": "TestList",
    "consoleLogLevel": "INFO"
  },
  "WebDriver": {
    "browser": "Chrome",
    "url": "https://www.saucedemo.com/",
    "remoteAddress": "http://localhost:4444/wd/hub",
    "pageLoadTimeout": 20000,
    "elementTimeout": 10000
  }
}
```

## Main

| Parameter | Type | Required | Default | Description |
|-----------|------|:--------:|---------|-------------|
| `name` | string | ✅ | — | Name of the run, it is read and stored, the reporters of the current version do not use it |
| `threads` | integer | ✅ | — | Number of tests that run at the same time; the `-threads` argument of the run overrides it |
| `driverImpl` | string | ✅ | — | Class of the driver: `driver.web.WebDriver`, `driver.mobile.AndroidAppiumDriver` or `driver.mobile.IOSAppiumDriver` |
| `reporterImpl` | string or array of strings | ✅ | — | Class or list of classes of the reporters, for example `reporter.allure.AllureReporter` |
| `testSource` | string | ✅ | — | Class of the test list that implements `test.TestList`; the name of a class in the default package or the full class name |
| `consoleLogLevel` | string | ✅ | — | Level of the console log: `DEBUG`, `INFO`, `WARN` or `ERROR`, case-insensitive |

Notes:

- `threads` must be present in the file even when the `-threads` argument is passed, the argument only
  replaces the value read from the file;
- `driverImpl` selects the block of the driver that is read from the configuration: a value that contains
  `driver.web` reads `WebDriver`, a value that contains `driver.mobile` reads `AppiumDriver`;
- reporters that are not listed in `reporterImpl` are not enabled and their blocks are not read;
- an unknown `consoleLogLevel` value is written to the log as a warning and the level stays `INFO`; the
  text of the warning names `WARN`, which does not change the value in use.

## WebDriver

The block is read when `Main.driverImpl` contains `driver.web`.

| Parameter | Type | Required | Description |
|-----------|------|:--------:|-------------|
| `browser` | string | ✅ | Browser: `Chrome`, `Firefox`, `Edge` or `Safari`, case-insensitive |
| `url` | string | ✅ | Base URL of the application, page URLs are resolved against it |
| `remoteAddress` | string | ✅ | Address of the Selenium Remote WebDriver (Selenium Grid or a standalone server) |
| `pageLoadTimeout` | milliseconds | ✅ | Timeout of page loading, it is set as the Selenium page load timeout and used by the `checkLoadPage` action |
| `elementTimeout` | milliseconds | ✅ | Timeout of the search of an element, used by `isExist`, `isNotExist`, `checkElementValue` and other element actions |

Notes:

- the web driver always connects to `remoteAddress`, a local WebDriver is not started;
- an unknown `browser` value is a configuration error and the run does not start.

## AppiumDriver

The block is read when `Main.driverImpl` contains `driver.mobile`.

| Parameter | Type | Required | Description |
|-----------|------|:--------:|-------------|
| `pageLoadTimeout` | milliseconds | ✅ | Timeout of `checkLoadPage` and of waiting for an alert |
| `elementTimeout` | milliseconds | ✅ | Timeout of the search of an element |
| `viewportRect` | object | ❌ | `{"left": 0, "top": 0, "width": 1080, "height": 2337}` — the screen area that is used for screenshots, swipes and long screenshots; by default it is requested from the device by the `mobile: viewportRect` command |
| `DesiredCapabilities` | object | ✅ | Capabilities that are passed to Appium for every device of the block |
| `devices` | object | ✅ | Devices available for the tests: every key is the name of the device |

A device has the following parameters:

| Parameter | Type | Required | Description |
|-----------|------|:--------:|-------------|
| `remoteAddress` | string | ✅ | Address of the Appium server of the device |
| `DesiredCapabilities` | object | ✅ | Capabilities of the device, they override the capabilities of the block |

Notes:

- the capabilities of the block are merged with the capabilities of the device, the values of the device
  win, so `platformName`, `appium:app` and `appium:appPackage` (`appium:bundleId` on iOS) can be set once
  for every device;
- every running test takes one free device from the list; when the list is empty the test waits up to 30
  minutes for a device and fails if no device is returned;
- a device that cannot start a session twice in a row is excluded from the pool for the rest of the run;
- `viewportRect` is useful when the `mobile: viewportRect` command of Appium is not available or returns
  wrong dimensions.

## Browser options

Lists of command line arguments of the browsers:

| Block | Browser | Applied |
|-------|---------|:-------:|
| `ChromeOptions` | Chrome | ✅ |
| `FirefoxOptions` | Firefox | ✅ |
| `EdgeOptions` | Edge | ✅ |
| `SafariOptions` | Safari | ❌ the block is read but the arguments are not passed to the driver |

```json
{
  "ChromeOptions": [
    "window-size=1280,1024",
    "force-device-scale-factor=1"
  ],
  "FirefoxOptions": [
    "--width=1280",
    "--height=1024"
  ],
  "EdgeOptions": [
    "window-size=1280,1024"
  ]
}
```

Notes:

- the type of the block is an array of strings, every string is one argument;
- every browser reads only its own list, the lists of the other browsers are ignored;
- the options are passed when the browser session is created, so they apply to the whole session.

## Screenshot

| Parameter | Type | Default | Description |
|-----------|------|---------|-------------|
| `takeScreenshotOnError` | boolean | `true` | Takes a screenshot of the screen for a `FAILED` or `BROKEN` step and attaches it to the report |
| `saveBaselineIfMissing` | boolean | `false` | Saves the actual screenshot as the baseline when the baseline file is missing |
| `allowableDifference` | integer | `20` | Number of differing pixels that is allowed; a larger difference saves the diff image and makes the step `BROKEN` |
| `waitTimeBeforeScreenshot` | milliseconds | `0` | Pause before a screenshot is taken |
| `executeJavaScriptBeforeScreenshot` | resource path | — | JavaScript file that is executed before the screenshot; web only |
| `executeJavaScriptAfterScreenshot` | resource path | — | JavaScript file that is executed after the screenshot; web only |
| `expandIgnoredAreasByPixels` | integer | `0` | Expands every ignored area by the number of pixels on each side before the comparison |
| `baselineScreenshotDir` | path | `""` | Directory of the baseline screenshots |
| `actualScreenshotDir` | path | `""` | Directory of the actual and diff screenshots |
| `errorScreenshotFormat` | string | `WebP` | Format of the screenshots of failed steps: `JPEG`, `PNG` or `WebP`, see [Error screenshot format and quality](#error-screenshot-format-and-quality) |
| `errorScreenshotQuality` | integer | `80` | Compression quality of `JPEG` and `WebP` from 10 to 100 |

Notes:

- screenshots are taken by the `checkLoadPage` action when `takeScreenshot { }` is called inside the step,
  the `takeScreenshotOnError` parameter covers the error screenshots of failed steps;
- `baselineScreenshotDir` and `actualScreenshotDir` are mandatory for the comparison: when at least one of
  them is empty, a step with a screenshot becomes `BROKEN` with the message about the unspecified paths;
- `executeJavaScriptBeforeScreenshot` and `executeJavaScriptAfterScreenshot` are read as resources of the
  classpath, so the value is the full path in the resources, for example `js/before_screenshot.js`; the
  files must exist, otherwise the configuration is not read;
- `waitTimeBeforeScreenshot` is used by all the drivers, a page may also set its own
  `waitTimeBeforeScreenshot` in the page data;
- `expandIgnoredAreasByPixels` is applied to the ignored areas of the page (`ignoredElements`,
  `ignoredRectangles`) before the images are compared.

### Screenshot files and directories

Screenshots are stored in subdirectories of the configured directories, the file name is built from the
test identifier and the step path:

| File | Path | Format |
|------|------|--------|
| Baseline | `<baselineScreenshotDir>/<testId>/<parentId>_<stepId>.png` | PNG |
| Actual | `<actualScreenshotDir>/<sessionId>/<testId>/<parentId>_<stepId>.png` | PNG |
| Diff | `<actualScreenshotDir>/<sessionId>/<testId>/<parentId>_<stepId>_marked.png` | PNG |

- `<testId>` is the identifier of the test from `@TestCase(id = "<id>", name = "<name>")`;
- `<parentId>` is the path of the parent steps with dots replaced by underscores: the step `02` inside the
  step `01` of the test `TEST_01` gives `TEST_01_01_02.png`, a step of the test itself gives
  `TEST_01_02.png`;
- `<sessionId>` is the timestamp of the run (`MainConfig.sessionId`), so every run has its own directory of
  actual screenshots;
- the directories are created automatically, the baseline file is also written when
  `saveBaselineIfMissing` is enabled;
- the diff file is written only when the difference is larger than `allowableDifference`;
- a step whose baseline file is missing becomes `BROKEN` (the file is saved when `saveBaselineIfMissing`
  is enabled), so the first run with a new page produces the baseline files and marks these steps
  `BROKEN`.

### Error screenshot format and quality

`errorScreenshotFormat` sets the format of the screenshots attached to failed steps: `JPEG`, `PNG` or
`WebP`, case-insensitive. The default is `WebP`. The format applies to every enabled reporter: the
screenshot stored in the database, the file attached to the Allure report and the file next to the CSV
report.

`errorScreenshotQuality` sets the compression quality of `JPEG` and `WebP` as a percentage from 10 to 100.
The default is 80. It does not affect `PNG`, which is always stored without loss.

- A format other than `JPEG`, `PNG` and `WebP` is replaced by `WebP`, and a warning naming the parameter
  and the value is written to the log. The run continues.
- A quality outside 10-100 is clamped to the nearest bound, and a warning naming the parameter and the
  value is written to the log. The run continues.
- A fractional number is truncated to an integer before the range check.
- A quality that cannot be read as an integer, such as a non-numeric or an empty string, is a configuration
  error and the run does not start.
- Comparison screenshots (`actual`, `baseline`, `diff`) are always saved as PNG files and keep the
  `image/png` attachment type, regardless of these parameters.

## PreloaderElements

Locators of the preloaders that are waited out by the `checkLoadPage` action:

```json
{
  "PreloaderElements": [
    "//div[contains(@class,'example-preloader')]",
    "//*[@resource-id='com.example.app:id/progress']"
  ]
}
```

- the list contains XPath locators, the locator type is not set for the elements of this block;
- the page is considered loaded when none of the elements is displayed on web and iOS and when none of
  them is found on Android;
- the check is skipped by `skipPreloaderCheck()` inside the `checkLoadPage` step;
- an absent block means that the preloader check is not performed.

## DatabaseList

Databases that are available for the `executeSql` action:

```json
{
  "DatabaseList": {
    "TestDatabase1": {
      "url": "jdbc:postgresql://db_host_1:5432/db_1",
      "username": "db_user_1",
      "password": "db_password_1",
      "description": "Test database 1"
    }
  }
}
```

| Parameter | Type | Required | Description |
|-----------|------|:--------:|-------------|
| `url` | string | ✅ | JDBC URL of the database |
| `username` | string | ✅ | User of the database |
| `password` | string | ✅ | Password of the database |
| `description` | string | ✅ | Description of the database, kept with the entry |

Notes:

- the key of the block is the name that is passed to `executeSql("TestDatabase1") { ... }`;
- all four fields are read as strings and a missing field is not an error of the configuration: it is
  read as the text `null`, so a missing `url`, `username` or `password` fails later, when the connection
  is opened;
- `DatabaseList` is independent of the `DatabaseReporter` block: the first one is used by the tests, the
  second one stores the results of the run.

## UserList

Users that are available for the `importUser` action:

```json
{
  "UserList": {
    "User1": {
      "login": "user_login_1",
      "password": "user_password_1"
    }
  }
}
```

- the key of the block is the name that is passed to `importUser("User1", "user")`;
- the names of the fields are free, every field becomes a variable of the test storage with the name
  `<prefix>_<field>`, so the example above gives `user_login` and `user_password`;
- the values of all fields are read as strings.

## Reporters

The blocks of the reporters are `AllureReporter`, `CsvReporter` and `DatabaseReporter`. They are read only
when the reporter is listed in `Main.reporterImpl`:

```json
{
  "Main": {
    "reporterImpl": [
      "reporter.allure.AllureReporter",
      "reporter.csv.CsvReporter"
    ]
  },
  "AllureReporter": {
    "reportDir": "/home/user/reports/allure-results"
  },
  "CsvReporter": {
    "reportDir": "/home/user/reports/csv-results"
  }
}
```

The parameters of every reporter, the default directories and the requirements of the Database reporter:
[reporter_usage.md](reporter_usage.md).

## Full examples

### Sample Configuration for Web Tests

```json
{
  "Main": {
    "name": "WebTest",
    "threads": 5,
    "driverImpl": "driver.web.WebDriver",
    "reporterImpl": "reporter.allure.AllureReporter",
    "testSource": "TestList",
    "consoleLogLevel": "DEBUG"
  },
  "Screenshot": {
    "takeScreenshotOnError": true,
    "errorScreenshotFormat": "WebP",
    "errorScreenshotQuality": 80,
    "saveBaselineIfMissing": true,
    "allowableDifference": 20,
    "waitTimeBeforeScreenshot": 0,
    "executeJavaScriptBeforeScreenshot": "js/before_screenshot.js",
    "executeJavaScriptAfterScreenshot": "js/after_screenshot.js",
    "baselineScreenshotDir": "/home/user/Screenshots/Web/template",
    "actualScreenshotDir": "/home/user/Screenshots/Web/current"
  },
  "WebDriver": {
    "browser": "Chrome",
    "url": "https://www.example.com/",
    "remoteAddress": "http://localhost:4444/wd/hub",
    "pageLoadTimeout": 20000,
    "elementTimeout": 10000
  },
  "ChromeOptions": [
    "window-size=1280,1024",
    "force-device-scale-factor=1"
  ],
  "FirefoxOptions": [
    "--width=1280",
    "--height=1024"
  ],
  "PreloaderElements": [
    "//div[contains(@class,'example-preloader')]"
  ],
  "DatabaseList": {
    "TestDatabase1": {
      "url": "jdbc:postgresql://db_host_1:5432/db_1",
      "username": "db_user_1",
      "password": "db_password_1",
      "description": "Test database 1"
    },
    "TestDatabase2": {
      "url": "jdbc:postgresql://db_host_2:5432/db_2",
      "username": "db_user_2",
      "password": "db_password_2",
      "description": "Test database 2"
    }
  },
  "UserList": {
    "User1": {
      "login": "user_login_1",
      "password": "user_password_1"
    },
    "User2": {
      "login": "user_login_2",
      "password": "user_password_2"
    }
  }
}
```

### Sample Configuration for Android Tests

```json
{
  "Main": {
    "name": "AndroidTest",
    "threads": 2,
    "driverImpl": "driver.mobile.AndroidAppiumDriver",
    "reporterImpl": "reporter.allure.AllureReporter",
    "testSource": "TestList",
    "consoleLogLevel": "DEBUG"
  },
  "Screenshot": {
    "takeScreenshotOnError": true,
    "errorScreenshotFormat": "WebP",
    "errorScreenshotQuality": 80,
    "saveBaselineIfMissing": true,
    "allowableDifference": 20,
    "waitTimeBeforeScreenshot": 0,
    "baselineScreenshotDir": "/home/user/Screenshots/Android/template",
    "actualScreenshotDir": "/home/user/Screenshots/Android/current"
  },
  "AppiumDriver": {
    "pageLoadTimeout": 20000,
    "elementTimeout": 10000,
    "DesiredCapabilities": {
      "platformName": "ANDROID",
      "appium:platformVersion": "13.0",
      "appium:app": "/home/user/Android/apk/some-app.apk",
      "appium:automationName": "UIAutomator2",
      "appium:fullReset": true,
      "appium:enableMultiWindows": true,
      "appium:newCommandTimeout": 90
    },
    "devices": {
      "AndroidEmulator1": {
        "remoteAddress": "http://localhost:4723",
        "DesiredCapabilities": {
          "appium:deviceName": "Android_13_1",
          "appium:udid": "emulator-5554",
          "appium:systemPort": 8200
        }
      },
      "AndroidEmulator2": {
        "remoteAddress": "http://localhost:4724",
        "DesiredCapabilities": {
          "appium:deviceName": "Android_13_2",
          "appium:udid": "emulator-5556",
          "appium:systemPort": 8201
        }
      }
    }
  },
  "DatabaseList": {
    "TestDatabase1": {
      "url": "jdbc:postgresql://db_host_1:5432/db_1",
      "username": "db_user_1",
      "password": "db_password_1",
      "description": "Test database 1"
    }
  },
  "UserList": {
    "User1": {
      "login": "user_login_1",
      "password": "user_password_1"
    }
  }
}
```

### Sample Configuration for iOS Tests

```json
{
  "Main": {
    "name": "iOSTest",
    "threads": 2,
    "driverImpl": "driver.mobile.IOSAppiumDriver",
    "reporterImpl": "reporter.allure.AllureReporter",
    "testSource": "TestList",
    "consoleLogLevel": "DEBUG"
  },
  "Screenshot": {
    "takeScreenshotOnError": true,
    "errorScreenshotFormat": "WebP",
    "errorScreenshotQuality": 80,
    "saveBaselineIfMissing": true,
    "allowableDifference": 20,
    "waitTimeBeforeScreenshot": 0,
    "baselineScreenshotDir": "/home/user/Screenshots/iOS/template",
    "actualScreenshotDir": "/home/user/Screenshots/iOS/current"
  },
  "AppiumDriver": {
    "pageLoadTimeout": 20000,
    "elementTimeout": 10000,
    "DesiredCapabilities": {
      "platformName": "iOS",
      "appium:platformVersion": "17.2",
      "appium:app": "/Users/user/iOS/SomeApplication.app",
      "appium:automationName": "XCUITest",
      "appium:fullReset": false,
      "appium:newCommandTimeout": 90
    },
    "devices": {
      "Simulator1": {
        "remoteAddress": "http://localhost:4723",
        "DesiredCapabilities": {
          "appium:deviceName": "iPhone 15 (1)",
          "appium:udid": "3e59b38f-578e-43ab-9c6d-f5758fbfc672"
        }
      },
      "Simulator2": {
        "remoteAddress": "http://localhost:4724",
        "DesiredCapabilities": {
          "appium:deviceName": "iPhone 15 (2)",
          "appium:udid": "af6aad40-b2e7-442c-b707-be3950d633d6"
        }
      }
    }
  },
  "DatabaseList": {
    "TestDatabase1": {
      "url": "jdbc:postgresql://db_host_1:5432/db_1",
      "username": "db_user_1",
      "password": "db_password_1",
      "description": "Test database 1"
    }
  },
  "UserList": {
    "User1": {
      "login": "user_login_1",
      "password": "user_password_1"
    }
  }
}
```

## Deprecated `Screenshot` parameters

The deprecated parameters `currentScreenshotDir`, `templateScreenshotDir` and `saveTemplateIfMissing` are
still accepted. A deprecation warning is written to the log for each of them. If both the new and the
deprecated parameter are set, the new one wins.

| Deprecated parameter | Replacement |
|----------------------|-------------|
| `currentScreenshotDir` | `actualScreenshotDir` |
| `templateScreenshotDir` | `baselineScreenshotDir` |
| `saveTemplateIfMissing` | `saveBaselineIfMissing` |
