**English** | [Русский](README.ru.md)

# DSTestRunner

Framework for writing and running autotests: UI tests for web applications and mobile applications,
screenshot comparison and result reporting.

Tests are written in Kotlin as plain classes built with `TestBuilder`. A test consists of steps
(`before`, `steps`, `after`), every step is an action call that returns a result which is written to the
reporters. The runner reads its settings from a JSON configuration file that is stored in the resources
of the module with the tests.

## Contents

- [Features](#features)
- [Requirements](#requirements)
- [Project structure](#project-structure)
- [Quick start](#quick-start)
- [Configuration](#configuration)
- [Writing tests](#writing-tests)
- [Running tests](#running-tests)
- [Reports](#reports)
- [Screenshots](#screenshots)
- [Documentation](#documentation)
- [Examples](#examples)
- [License](#license)

## Features

- Simple writing of autotests in Kotlin: page objects, composite steps, optional steps
- Screenshot comparison: baseline, actual and diff images, ignored areas, allowable difference
- Support for testing web applications in browsers:
  - Google Chrome and Chromium-based
  - Mozilla Firefox
  - Microsoft Edge
  - Safari
- Support for testing mobile applications:
  - Android
  - iOS
- Support for saving results in formats:
  - Allure Report
  - CSV
  - Database (PostgreSQL) of the report application
- Several reporters can be enabled at the same time

## Requirements

- JDK 19 or newer; the project is built and checked on JDK 21. No Java toolchain is pinned in the
  build scripts
- Gradle 9.9.4, downloaded automatically by the wrapper (`./gradlew`)
- Kotlin 2.5.0, the plugin version is set in the `gradle/libs.versions.toml` version catalog
- For web tests: a running Selenium Remote WebDriver (Selenium Grid or a standalone server), because the
  `driver.web.WebDriver` driver always connects to the `remoteAddress` from the configuration
- For mobile tests: a running Appium server, devices or emulators and their identifiers in the configuration
- For the Database reporter: a PostgreSQL database with the schema created by the report application

The patched AShot library used for screenshots is already included in `core/libs`, no additional
downloads are needed.

## Project structure

```
DSTestRunner/
├── core/                  # the framework: actions, drivers, reporters, configuration, localization
│   ├── libs/              # bundled dependencies (patched AShot)
│   └── src/main/kotlin/   # action/, config/, driver/, logger/, reporter/, storage/, test/, utils/
├── example-web-tests/     # sample web tests (page objects, test list, configuration.json)
├── docs/                  # documentation
│   ├── en/                # English documentation
│   │   └── actions/       # detailed description of individual actions
│   └── ru/                # Russian documentation
│       └── actions/       # detailed description of individual actions
├── build.gradle.kts
├── settings.gradle.kts
└── gradlew
```

A module with tests is a Gradle module with the Kotlin plugin and the `application` plugin. It depends on
the `:core` project, has the main class `MainKt` in its build script and contains:

- a test list class that implements `test.TestList` and returns the tests to run;
- test classes that extend `test.TestBuilder`;
- page objects (classes that extend `test.page.Page` with `test.page.Element` elements);
- resources: the configuration file (`configuration.json`), SQL files (`sql/`), JavaScript files (`js/`).

## Quick start

### 1. Configuration file

Create `configuration.json` in `src/main/resources` of the module with the tests. The file is read from the
classpath (resources), not from the file system, and the name `configuration.json` is used when the
`-configuration` argument is not passed.

A minimal configuration for web tests:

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

The `WebDriver` block is required for `driver.web.WebDriver`; for mobile tests the `driver.mobile.*`
drivers use the `AppiumDriver` block instead. The `Screenshot`, `ChromeOptions`, `FirefoxOptions`,
`EdgeOptions`, `SafariOptions`, `PreloaderElements`, `DatabaseList`, `UserList` blocks and the reporter
blocks are optional and described in [docs/en/config_example.md](docs/en/config_example.md).

### 2. Test list

The `Main.testSource` parameter names a class that implements `test.TestList` and returns the tests to run:

```kotlin
import test.TestBuilder
import test.TestList
import tests.LoginAndLogoutTest
import kotlin.reflect.KClass

@Suppress("unused")
class TestList : TestList {
    private val tests = listOf(
        LoginAndLogoutTest::class,
    )

    override fun getTestList(): List<KClass<out TestBuilder>> {
        return tests
    }
}
```

### 3. A test

A test class extends `test.TestBuilder`. The metadata of the test is declared by annotations, and the
scenario is written in `execute`. Imports of the actions and page objects are omitted below:

```kotlin
@TestCase(id = "TEST_01", name = "Login and logout")
@TestSuite("Authentication", "User Login")
@Allure(description = "User Login/Logout Direct Test", severity = SeverityLevel.BLOCKER)
class LoginAndLogoutTest : TestBuilder() {
    override fun execute() {
        before {
            step("01_before", openBrowser(loginPage))
            step("02_before", checkLoadPage(loginPage))
        }
        step("01", setFieldValue(loginPage.usernameEdit, standardUser.login))
        step("02", setFieldValue(loginPage.passwordEdit, standardUser.password))
        step("03", click(loginPage.loginButton))
        step("04", checkLoadPage(inventoryPage))
        after {
            step("01_after", closeBrowser())
        }
    }
}
```

### 4. Run

```shell
./gradlew :<module_name>:run --args="-configuration=configuration.json -threads=2 -tests=LoginAndLogoutTest"
```

## Configuration

The configuration file has the following top level blocks:

| Block | Description |
|-------|-------------|
| `Main` | Name of the run, number of threads, driver and reporters, test list class and console log level. Required |
| `WebDriver` | Browser, application URL, address of the Selenium server and timeouts. Required for `driver.web.WebDriver` |
| `AppiumDriver` | Timeouts, common desired capabilities and the list of devices. Required for `driver.mobile.*` |
| `ChromeOptions`, `FirefoxOptions`, `EdgeOptions`, `SafariOptions` | Lists of browser command line arguments |
| `Screenshot` | Error screenshot format and quality, screenshot comparison settings and directories |
| `PreloaderElements` | Locators of preloaders that are waited out on page loading |
| `DatabaseList` | Databases available for the `executeSql` action |
| `UserList` | Users available for the `importUser` action |
| `AllureReporter`, `CsvReporter`, `DatabaseReporter` | Settings of the enabled reporters |

Full examples for web, Android and iOS tests, the description of the screenshot parameters and the list of
deprecated `Screenshot` parameters: [docs/en/config_example.md](docs/en/config_example.md).

Reporters and their settings: [docs/en/reporter_usage.md](docs/en/reporter_usage.md).

## Writing tests

A test extends `test.TestBuilder`; the metadata of the test is declared by annotations:

```kotlin
@TestCase(id = "TEST_01", name = "My test")
@TestSuite("Section", "Subsection")
@TestTags("smoke")
@Allure(id = "101", description = "The description of the test")
class MyTest : TestBuilder() {
    override fun execute() {
        // the scenario of the test
    }
}
```

- `@TestCase(id, name)` — required, the identifier and the name of the test in the reports; the identifier
  must be unique within the list of the tests;
- `@TestSuite(levels...)` — the path of the sections of the test, at most 10 levels; a reporter may map the
  levels to the hierarchy of its report, the Allure reporter reads the first three of them as `epic`,
  `feature` and `story` when `@Allure` leaves all three empty;
- `@TestTags(values...)` — the tags of the test, the values are trimmed and the duplicates are dropped;
- `@Allure(...)` — the metadata of the Allure report: `id`, `epic`, `feature`, `story`, `description`,
  `severity`, `tmsLink`, `issue` and the links;
- `@DisabledTest(reason = "...")` — the test is not started, the reason is printed in the list of the
  disabled tests.

The `execute` method of the test contains the parts of the test:

- `before { }` — preparation steps, they are executed before the main steps;
- the steps of the test — the main steps, they are called directly in `execute`;
- `after { }` — completion steps, they are executed after the main steps;
- `step("<step_id>", <action>)` — a step with an action, the action is a function call such as
  `click(element)`, `setPage(page)`, `checkLoadPage(page)`;
- `step("<step_id>", <action>, name = "<name>")` — the same step with the name of the step instead of the
  default name of the action;
- `step("<step_id>", "<name>") { }` — a composite step, the other steps are called in its body and form the
  nested steps of the step; the nested steps of the step are not executed if a required nested step has
  failed;
- `step("<step_id>", <action>, optional = true)` and `step("<step_id>", "<name>", optional = true) { }` —
  an optional step, the failure of an optional step does not stop the test.

The steps are allowed in `execute` only: a call of `step`, `before` or `after` outside it, including a helper
called in `init`, fails with `IllegalStateException` that names `override fun execute()`.

Step identifiers form the step path in the report, for example `TEST_01.01.02`.

Values obtained during the test (from `setValueToStorage`, `importUser`, `executeSql`, `getUrlValue`) are
stored in the test storage and can be used in the following steps as `{alias}` placeholders. Substitution is
performed in action parameters: in the values passed to `setFieldValue`, `checkElementValue` and
`setSelectValue`, in the SQL text of `executeSql`, in the script of `executeJavaScript`, in the URL
parameters of `setPage` and in the locator arguments passed through `locatorArgument(...)`. A placeholder
in the locator string itself is not replaced.

The list of all available actions with the supported platforms:
[docs/en/actions.md](docs/en/actions.md). Detailed description of individual actions with usage examples:
[docs/en/actions/](docs/en/actions/).

Page objects are classes that extend `test.page.Page`; elements are created with `test.page.Element` and
`test.element.Locator`:

```kotlin
class LoginPage(pageData: PageData) : Page(pageData) {
    val usernameEdit = Element(Locator("//input[@id='user-name']"), displayName = "Username")
    val passwordEdit = Element(Locator("//input[@id='password']"), displayName = "Password")
    val loginButton = Element(Locator("//input[@id='login-button']"), displayName = "Login")
}
```

## Running tests

Tests are run by the Gradle `run` task of the module with the tests:

```shell
./gradlew :<module_name>:run --args="<arguments>"
```

Available arguments (all of them are optional):

| Argument | Description | Default |
|----------|-------------|---------|
| `-configuration` | Name of the configuration file, a resource on the classpath | `configuration.json` |
| `-threads` | Number of tests running simultaneously, overrides `Main.threads` | `Main.threads` |
| `-tests` | Comma separated simple class names of the tests to run | all tests of the test list |
| `-tags` | Comma separated tags, a test is selected when it has at least one of them; the case is ignored | all tests |
| `-suite` | Comma separated paths of the suite, the levels are separated by `/`, a test is selected when its levels start with the path; the case matters | all tests |
| `-id` | Comma separated identifiers of the tests, a test is selected when its identifier matches exactly | all tests |

Notes:

- `-tests` matches the simple class names of the tests (`LoginAndLogoutTest`, not the full class name);
  names that do not match any test of the test list are skipped, so a run may start with fewer tests or
  without tests at all — check the `Tests to run` line in the log;
- the values of one argument are joined by OR, different arguments are joined by AND: `-tags=smoke -suite=A/B`
  selects the tests with the tag `smoke` whose suite starts with `A/B`;
- the tests are processed in a fixed order: the metadata of the whole test list is validated, then the
  `-tests` argument selects the classes, then the metadata filters select the classes, then the tests with
  `@DisabledTest` are separated; a class that the run does not start is never created;
- a test with `@DisabledTest` is not started, the log prints the list of the disabled tests with their
  reasons and the summary `Tests to run: <X> (total: <T>, filtered out: <Y>, disabled: <Z>)`;
- every test runs in a separate thread with its own reporter session and its own value storage, and the
  driver session is created by `openBrowser` / `openApp` inside that thread, so the number of threads is
  limited by the number of browsers or devices available in the Selenium and Appium servers;
- `Main.threads` must be present in the configuration even if `-threads` is passed.

#### Example

```shell
./gradlew :example-web-tests:run --args="-configuration=configuration.json -threads=12 -tests=LoginAndLogoutTest,LoginFormValidationTest"
```

## Reports

Reporters are enabled by the `Main.reporterImpl` parameter. It can be a single reporter name or a list of
names to save the report in several formats at once:

```json
{
  "Main": {
    "reporterImpl": [
      "reporter.allure.AllureReporter",
      "reporter.database.DatabaseReporter"
    ]
  }
}
```

Available reporters:

- `reporter.allure.AllureReporter` — Allure Report results, by default in `build/allure-results` of the
  module; the report can be viewed with the Allure command line (`allure serve build/allure-results`);
- `reporter.csv.CsvReporter` — a file with the steps of every test, by default in `build/csv-results`;
- `reporter.database.DatabaseReporter` — runs, tests and steps in a PostgreSQL database of the report
  application. The project must already exist there, `projectId` (a UUID) is a mandatory parameter.

Settings, defaults and the description of the error screenshot parameters:
[docs/en/reporter_usage.md](docs/en/reporter_usage.md).

## Screenshots

A screenshot is taken by the `checkLoadPage` action when `takeScreenshot(...)` is called inside the step,
for example `step("02", checkLoadPage(loginPage) { takeScreenshot() })`.
The image is compared with the baseline image of the same test and step:

- the baseline image is stored in `Screenshot.baselineScreenshotDir`, the actual image and the diff image
  are stored in `Screenshot.actualScreenshotDir`;
- `Screenshot.allowableDifference` sets the allowed number of differing pixels; when it is exceeded, a
  diff image is saved;
- `Screenshot.saveBaselineIfMissing` saves the actual image as the new baseline when the baseline is
  missing;
- a step with a missing baseline, with a difference above the allowed one or with unspecified screenshot
  directories becomes `BROKEN`;
- `Screenshot.takeScreenshotOnError` takes a screenshot for failed steps, its format and quality are set by
  `Screenshot.errorScreenshotFormat` (`JPEG`, `PNG` or `WebP`) and `Screenshot.errorScreenshotQuality`.

Comparison screenshots are always saved as PNG files. The `Screenshot` parameters are described in
[docs/en/config_example.md](docs/en/config_example.md).

## Documentation

| Document | Contents |
|----------|----------|
| [docs/en/writing_tests.md](docs/en/writing_tests.md) | How a test is written: steps, page objects, elements, the test storage, statuses, logging |
| [docs/en/config_example.md](docs/en/config_example.md) | Every block and every parameter of the configuration with the default values |
| [docs/en/actions.md](docs/en/actions.md) | List of all available actions and the supported platforms |
| [docs/en/actions/](docs/en/actions/) | A page for every action: signature, parameters and usage examples |
| [docs/en/screenshots.md](docs/en/screenshots.md) | Screenshots and the comparison: baseline, actual and diff images, ignored areas, long screenshots |
| [docs/en/reporter_usage.md](docs/en/reporter_usage.md) | Allure, CSV and Database reporters, Allure metadata, error screenshot format, comparison of the reporters |
| [docs/en/troubleshooting.md](docs/en/troubleshooting.md) | The messages of the runner and what to do about them |
| [CONTRIBUTING.md](CONTRIBUTING.md) | How to build the project, the structure of the code, how to add an action or a parameter |

## Examples

The `example-web-tests` directory contains sample web tests for the public site `saucedemo.com`:

- `pages/` — page objects and page lists;
- `tests/` — tests with composite steps;
- `users/` — test users used in the tests;
- `TestList.kt` — the test list class;
- `src/main/resources/configuration.json` — a configuration file: it expects a Selenium server at
  `http://localhost:4444/wd/hub`, and the screenshot directories are absolute paths of the author's
  machine — adjust them before the first run.

The example has its own `run` task and can be started directly:

```shell
./gradlew :example-web-tests:run
```

## License

The project is licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE) for details.
