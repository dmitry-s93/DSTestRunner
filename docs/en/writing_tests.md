**English** | [Русский](../ru/writing_tests.md)

# Writing tests

This guide describes how a test is written: the structure of a test class, the steps, the page objects and
the test storage. The list of actions is in [actions.md](actions.md), the configuration in
[config_example.md](config_example.md).

## Contents

- [Structure of the project with tests](#structure-of-the-project-with-tests)
- [A test class](#a-test-class)
- [Steps](#steps)
- [Parts of a test: before, steps, after](#parts-of-a-test-before-steps-after)
- [Optional steps and composite steps](#optional-steps-and-composite-steps)
- [Reusable steps](#reusable-steps)
- [Page objects](#page-objects)
- [Page description: PageData](#page-description-pagedata)
- [Elements](#elements)
- [Locators](#locators)
- [Parameterized elements](#parameterized-elements)
- [The name-based page API](#the-name-based-page-api)
- [The test storage](#the-test-storage)
- [Statuses and how the test stops](#statuses-and-how-the-test-stops)
- [Logging](#logging)

## Structure of the project with tests

A module with tests is a Gradle module with the `kotlin("jvm")` and `application` plugins, the dependency
on `:core` and the main class `MainKt`. The Kotlin 2.5.0 plugin version is set in the
`gradle/libs.versions.toml` version catalog, so the module applies the plugin with an alias:

```kotlin
plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(project(":core"))
}

application {
    mainClass.set("MainKt")
}
```

The module contains:

| Path | Contents |
|------|----------|
| `src/main/kotlin/TestList.kt` | The list of tests to run, the name is set by `Main.testSource` |
| `src/main/kotlin/tests/` | Test classes and the functions of their steps |
| `src/main/kotlin/pages/` | Page objects and the lists of pages |
| `src/main/kotlin/users/` | Test users, when they are used as constants of the code |
| `src/main/resources/configuration.json` | The configuration file, read from the classpath |
| `src/main/resources/sql/` | SQL files for `executeSql` |
| `src/main/resources/js/` | JavaScript files for `executeJavaScript` and for the screenshot settings |

The list of tests is a class that implements `test.TestList`:

```kotlin
import test.TestBuilder
import test.TestList
import tests.authentication.loginAndLogout.LoginAndLogoutTest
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

The order of the classes in the list is the order in which they are submitted to the thread pool, the
parallelism is set by `Main.threads` and the `-threads` argument.

## A test class

A test is a class that extends `test.TestBuilder`. The metadata of the test is declared by annotations
above the class, and the scenario of the test is written in `execute`:

```kotlin
@TestCase(id = "TEST_01", name = "Login and logout")
@TestSuite("Authentication", "User Login")
@TestTags("smoke", "regression")
@Allure(id = "101", description = "User Login/Logout Direct Test", severity = SeverityLevel.BLOCKER)
class LoginAndLogoutTest : TestBuilder() {
    override fun execute() {
        // the content of the test
    }
}
```

- `@TestCase` is required: the identifier is used in the report, in the names of the screenshot files and
  in the CSV file, the name is shown in the report; the identifier and the name must not be blank and the
  identifier must be unique within the list of the tests;
- `@TestSuite` is the path of the sections of the test, from the top section to the bottom one: the runner
  filters the tests by it, and a reporter may map the levels to the hierarchy of its report (the Allure
  reporter does, see [reporter_usage.md](reporter_usage.md)); at most 10 levels are allowed;
- `@TestTags` are the tags of the test: the runner filters the tests by them, a tag matches regardless of
  the case, the values are trimmed and the duplicates are dropped;
- `@Allure` is the metadata of the Allure report: `id`, `epic`, `feature`, `story`, `description`,
  `severity`, `tmsLink`, `issue` and the links; an empty value means "not set";
- `@DisabledTest(reason = "...")` switches the test off: the test is neither created nor started and the
  reason is printed in the list of the disabled tests;
- the scenario of the test is written in `override fun execute()`: the steps are allowed there only;
- the class must have a constructor without parameters, the runner creates it by reflection;
- the fields of the class are available in all the blocks of the test.

## Steps

A step is created by the `step` function. There are two forms:

```kotlin
// A step with an action: the action is executed at once and its result is the result of the step
step("01", click(loginPage.loginButton))

// A composite step with nested steps
step("01", "Login and logout") {
    step("01", setFieldValue(loginPage.usernameEdit, "{user_login}"))
    step("02", setFieldValue(loginPage.passwordEdit, "{user_password}"))
    step("03", click(loginPage.loginButton))
}
```

The nested steps are called in the body of the composite step: the failure of a required nested step stops
the rest of the nested steps of the step, and the block `after` of the step still runs.

A step is required by default: a `FAILED` or `BROKEN` step stops the test. The parameter `optional` of
`step(...)` makes the step optional:

```kotlin
// An optional composite step
step("02", "Negative case", optional = true) {
    step("01", click(loginPage.loginButton))
}

// An optional step with an action
step("03", checkElementValue(loginPage.errorMessage, "Invalid credentials"), optional = true)
```

The identifier of a step is a part of the step path in the report: the identifier of the test followed by
the identifiers of the parent steps, for example `TEST_01.01.03`. Identifiers must be unique among the
steps of one parent, a duplicate is written with the warning `Duplicate step ID` in the log.

The name of a step is the default name of the action (for example `Clicking on the element "Login"`), it is
built from the action and its parameters. The name is set by the `name` parameter of `step(...)`:

```kotlin
step("01", checkLoadPage(loginPage), name = "Stayed on the login page")
```

The `name` parameter of `step(...)` is used for the step of that call only and is empty by default, so a
step without the parameter keeps the default name of its action. An empty value means no name as well, and
the value is used as it is written: the leading and the trailing spaces are kept.

The parameters of an action are set in the block of the action:

```kotlin
step("01", isExist(loginPage.errorMessage) {
    waitAtMostMillis = 0
})
```

## Parts of a test: before, steps, after

```kotlin
@TestCase(id = "TEST_01", name = "Login and logout")
class LoginAndLogoutTest : TestBuilder() {
    override fun execute() {
        before {
            step("01_before", openBrowser(loginPage))
            step("02_before", checkLoadPage(loginPage))
        }
        step("01", setFieldValue(loginPage.usernameEdit, "{user_login}"))
        step("02", setFieldValue(loginPage.passwordEdit, "{user_password}"))
        step("03", click(loginPage.loginButton))
        after {
            step("01_after", closeBrowser())
        }
    }
}
```

| Block | When it is executed | What happens when a required step fails |
|-------|---------------------|------------------------------------------|
| `before { }` | Before the steps of the test | The steps of the test are skipped, `after` is still executed |
| the steps of the test | The steps of the test | The rest of the steps is skipped, `after` is still executed |
| `after { }` | After the steps of the test, always | Nothing, the test is over |

Notes:

- the blocks are plain code that is executed one after another, `before`, the steps of the test and `after`
  are not separate phases of the runner: the open browser session, the page and the values of the test
  storage are the same for all three blocks;
- the steps of `before` and `after` are **not** added to the reports when they pass, only a failed step of
  `before` or `after` is added; the steps of the test itself are always added;
- the steps of `before` and `after` are still logged to the console;
- an open driver session is closed by `closeBrowser` or `closeApp` in `after`: when a session is left open,
  the next test in the same thread closes it with the warning `An open driver session was detected. It
  will be closed.`

## Optional steps and composite steps

The failure of a required step stops the test. An optional step does not:

```kotlin
step("01", setFieldValue(loginPage.usernameEdit, "{user_login}"))

step("02", "Negative case", optional = true) {
    step("01", click(loginPage.loginButton))
    step("02", checkElementValue(loginPage.errorMessage, "Invalid credentials"))
}

// the test continues after the optional step
step("03", click(loginPage.loginButton))
```

Notes:

- the parameter `optional` of `step(...)` makes the step optional: a `FAILED` or `BROKEN` step is written to
  the report and the test goes on instead of stopping; the status of the test is still the worst status of
  its steps, so a failed optional step makes the test failed;
- the parameter `optional` of a composite step makes the whole composite step optional: the steps inside it
  still stop the composite step, but the test continues;
- the parameter `optional` of a step with an action makes that action optional:
  `step("04", checkElementValue(loginPage.errorMessage, "Invalid credentials"), optional = true)`;
- the nested steps of a composite step stop at the first failure, the following nested steps are not
  executed;
- the steps of the skipped part are not written to the report at all: they were not executed.

The nested steps are called in the body of the composite step, and the optionality of a step is the
`optional` parameter of `step(...)`:

```kotlin
// the nested steps are called in the body of the composite step, the step is optional by the parameter
step("02", "Negative case", optional = true) {
    step("01", click(loginPage.loginButton))
}
```

An atomic step takes the same parameter: `step("04", checkElementValue(loginPage.errorMessage, "Invalid
credentials"), optional = true)` makes the action optional.

## Reusable steps

A group of steps that is used by several tests is a function that extends `TestBuilder`:

```kotlin
package tests.commonSteps

import action.actions.checkElementValue
import action.actions.checkLoadPage
import action.actions.click
import action.actions.setFieldValue
import pages.AuthorizationPageList.Companion.loginPage
import pages.ProductsPageList.Companion.inventoryPage
import test.TestBuilder

fun TestBuilder.login(userLogin: String, userPassword: String) {
    step("01", setFieldValue(loginPage.usernameEdit, userLogin))
    step("02", setFieldValue(loginPage.passwordEdit, userPassword))
    step("03", click(loginPage.loginButton))
    step("04", checkLoadPage(inventoryPage))
}
```

The function is called inside a composite step, so its steps get their own part of the step path:

```kotlin
step("01", "Login", optional = true) {
    login("{user_login}", "{user_password}")
}
```

The identifiers of the steps of the reused function are always `01`, `02`, ...: the path of a step is
unique because of the identifier of the composite step, so the same function can be called several times in
one test.

Data is passed to a reusable step either as a parameter or through the test storage:

```kotlin
fun TestBuilder.selectProduct(productName: String) {
    step("01", click(productsPage.productItem) {
        locatorArgument(productName)
    })
}
```

## Page objects

A page object is a class that extends `test.page.Page` and holds the elements of the page:

```kotlin
package pages.saucedemo

import test.element.Locator
import test.element.LocatorType
import test.page.Element
import test.page.Page
import test.page.PageData

class LoginPage(pageData: PageData) : Page(pageData) {
    val usernameEdit = Element(Locator("//input[@id='user-name']"), displayName = "Username")
    val passwordEdit = Element(Locator("//input[@id='password']"), displayName = "Password")
    val loginButton = Element(Locator("//input[@id='login-button']"), displayName = "Login")
    val errorMessage = Element(Locator("//div[contains(@class,'error-message-container')]/h3"),
        displayName = "Error message")
}
```

The page data describes the page itself and is created once in a list of pages:

```kotlin
package pages

import pages.saucedemo.LoginPage
import test.element.Locator
import test.page.PageData

class AuthorizationPageList {
    companion object {
        val loginPage = LoginPage(
            PageData(
                pageName = "Login",
                description = "Login page",
                urlPath = "",
                identifier = Locator("//input[@id='login-button']")
            )
        )
    }
}
```

The actions of a page are called by the page object:

```kotlin
step("01", openBrowser(loginPage))
step("02", checkLoadPage(loginPage))
step("03", click(loginPage.loginButton))
```

Notes:

- the page passed to `openBrowser`, `setPage` or `checkLoadPage` becomes the current page of the test;
- the page object itself is a plain class: it may contain `PageData` and a set of `Element`s, it must not
  contain the steps of a test;
- the page objects are created once for the whole run, they are shared by the threads of the tests, so a
  page object must not keep the state of a test.

## Page description: PageData

| Parameter | Required | Description |
|-----------|:--------:|-------------|
| `pageName` | ✅ | Name of the page, it is used in the names of the steps and in the report |
| `urlPath` | ❌ | Path of the page added to `WebDriver.url`, for example `inventory.html` or `product/{productId}`; an empty string opens the base URL |
| `identifier` | ❌ | Locator that is waited for by `checkLoadPage` |
| `description` | ❌ | Free text about the page |
| `elements` | ❌ | The elements of the page for the name-based page API, see [The name-based page API](#the-name-based-page-api) |
| `workArea` | ❌ | Locator of the area that is screenshotted when the step does not specify its own area |
| `ignoredElements` | ❌ | Locators that are ignored in the screenshot comparison |
| `ignoredRectangles` | ❌ | Rectangles that are ignored in the screenshot comparison |
| `waitTimeBeforeScreenshot` | ❌ | Pause in milliseconds before a screenshot of the page |

The URL of the page is resolved against `WebDriver.url` with `URI.resolve`, so a relative `urlPath` is
appended to the path of the base URL. A `{argument}` placeholder of the path is replaced by the
`setUrlArgument` of the `setPage` action; a placeholder that is left unreplaced cuts the URL at the
placeholder, so a page with arguments is opened only with all the arguments passed.

## Elements

An element is created with `test.page.Element`:

```kotlin
val loginButton = Element(
    locator = Locator("//button[@id='login']"),
    displayName = "Login",
    maxSize = 18,
    allowedChars = "0-9+()-",
    pattern = "\\+7\\(\\d{3}\\)-\\d{3}-\\d{2}-\\d{2}"
)
```

| Parameter | Default | Description |
|-----------|---------|-------------|
| `locator` | — | The locator of the element |
| `displayName` | — | The name of the element in the names of the steps and in the report |
| `maxSize` | `null` | Maximum length of the value, used by `checkInputField` |
| `allowedChars` | `null` | Allowed characters, used by `checkInputField` |
| `pattern` | `null` | Pattern of the value, used by `checkInputField` |

## Locators

A locator is created with `test.element.Locator(value, type, ignoreVisibility)`:

| Parameter | Default | Description |
|-----------|---------|-------------|
| `value` | — | The text of the locator in the format of its type |
| `type` | `null`, XPath is used | The type of the locator, one of `test.element.LocatorType` |
| `ignoreVisibility` | `false` | Skips the visibility check of the element on web and iOS |

`LocatorType` is an enum of the supported kinds of locators. The type is checked by the driver that
searches the element: a type that the driver does not support raises `UnsupportedOperationException` inside
the action, so the step becomes `BROKEN`.

| `LocatorType` | Driver | What the value is | Example |
|---------------|--------|-------------------|---------|
| `XPATH` | web, Android, iOS | An XPath expression | `//button[@id='login']` |
| `CSS_SELECTOR` | web | A CSS selector | `#login-form input[name='login']` |
| `CLASS_NAME` | web, Android, iOS | The name of the CSS class on web, of the Android class or of the iOS element type | `login-button` |
| `ID` | web, Android, iOS | The `id` attribute on web, the `resource-id` on Android, the `name` of an element on iOS | `login-button` |
| `ACCESSIBILITY_ID` | Android, iOS | The accessibility identifier of the element | `loginButton` |
| `ANDROID_UI_AUTOMATOR` | Android | An expression of Android UI Automator | `new UiSelector().text("Login")` |
| `ANDROID_CLASS_CHAIN` | Android | An expression of Android class chain | ``**/android.widget.TextView[`text == "Login"`]`` |
| `ANDROID_PREDICATE_STRING` | Android | A predicate string of Android | `text == "Login"` |
| `IOS_CLASS_CHAIN` | iOS | An expression of iOS class chain | ``**/XCUIElementTypeButton[`label == "Login"`]`` |
| `IOS_PREDICATE_STRING` | iOS | A predicate string of iOS | `type == 'XCUIElementTypeButton' AND label == 'Login'` |

`XPATH` is the default type: `Locator(value)` and `Locator(value, LocatorType.XPATH)` are the same. The
values of the enum are also used in the reports and in the messages of the errors: `XPath`,
`CSS Selector`, `Class Name`, `ID`, `Accessibility ID`, `Android UI Automator`, `Android Class Chain`,
`Android Predicate String`, `iOS Class Chain`, `iOS Predicate String`.

Examples for web:

```kotlin
// XPath, the type may be omitted
val loginButton = Element(Locator("//button[@id='login']"), displayName = "Login")

// CSS selector
val search = Element(Locator("#search-form input[name='query']", LocatorType.CSS_SELECTOR),
    displayName = "Search field")

// Class name of the CSS class
val fieldError = Element(Locator("input-error", LocatorType.CLASS_NAME), displayName = "Field error")

// Id of the element
val loginForm = Element(Locator("login-form", LocatorType.ID), displayName = "Login form")

// The element with a placeholder and the type set
val row = Element(
    locator = Locator("//tr[td[@class='row-name' and text()='%s']]", LocatorType.XPATH),
    displayName = "Row by name"
)

step("01", click(row) {
    locatorArgument("{RowName}")
})
```

Examples for Android:

```kotlin
// Id: the resource-id of the element
val loginButton = Element(Locator("com.example.app:id/login", LocatorType.ID), displayName = "Login")

// Class name: the name of the Android class of the element
val title = Element(Locator("android.widget.TextView", LocatorType.CLASS_NAME),
    displayName = "Screen title")

// Accessibility id
val closeButton = Element(Locator("closeButton", LocatorType.ACCESSIBILITY_ID),
    displayName = "Close")

// Android UI Automator
val byText = Element(
    Locator("new UiSelector().text(\"Login\")", LocatorType.ANDROID_UI_AUTOMATOR),
    displayName = "Button by text"
)
```

Examples for iOS:

```kotlin
// Id: the name of the element
val loginButton = Element(Locator("loginButton", LocatorType.ID), displayName = "Login")

// Class name: the XCUIElementType of the element
val title = Element(Locator("XCUIElementTypeStaticText", LocatorType.CLASS_NAME),
    displayName = "Screen title")

// Accessibility id
val closeButton = Element(Locator("closeButton", LocatorType.ACCESSIBILITY_ID),
    displayName = "Close")

// iOS class chain
val byText = Element(
    Locator("**/XCUIElementTypeButton[`label == \"Login\"`]", LocatorType.IOS_CLASS_CHAIN),
    displayName = "Button by label"
)

// iOS predicate string
val byLabel = Element(
    Locator("type == 'XCUIElementTypeButton' AND label == 'Login'", LocatorType.IOS_PREDICATE_STRING),
    displayName = "Button by label"
)
```

Notes:

- the type is not guessed from the value: a CSS selector without `LocatorType.CSS_SELECTOR` is treated as
  an XPath expression and the search fails;
- the visibility check is skipped by `Locator(value, type, ignoreVisibility = true)` on web and iOS, the
  Android driver does not check the visibility of elements at all, see [Locators](actions.md#locators);
- a locator is formatted by `String.format`, so `%s` is a placeholder and a percent sign that must be kept is
  written as `%%`;
- an `Element` is a plain description of the locator and the name: it keeps no state, so the same object can
  be used by several tests in different threads.

## Parameterized elements

An element of a list usually has a locator with a `%s` placeholder and a few nested elements inside it. Such
an element is a class that extends `Element`: the constructor takes the text of the locator and the nested
elements are built from the same text:

```kotlin
class ListItem(locatorText: String) : Element(
    Locator(locatorText, LocatorType.XPATH),
    displayName = "Item of the list"
) {
    val icon = Element(Locator("$locatorText/div[@class='item-icon']"), displayName = "Item icon")
    val title = Element(Locator("$locatorText/div[@class='item-title']"), displayName = "Item title")
    val subtitle = Element(Locator("$locatorText/div[@class='item-subtitle']"),
        displayName = "Item subtitle")
    val badge = Element(Locator("$locatorText/span[@class='item-badge']"), displayName = "Item badge")
    val value = Element(Locator("$locatorText//span[@class='item-value']"), displayName = "Item value")
}
```

The elements of the page are created once, the placeholder stays in the locator:

```kotlin
class ItemListPage(pageData: PageData) : Page(pageData) {
    val firstItem = ListItem(
        "//ul[@id='item-list']/li[div[@class='item-title']][1]"
    )
    val itemByTitle = ListItem(
        "//li[div[@class='item-title' and text()='%s']]"
    )
}
```

The argument of the placeholder is passed in every call of the element, so the locator of the element and
the locators of its nested elements get the same value:

```kotlin
// the element of the list is found by its title
step("01", click(itemListPage.itemByTitle) {
    locatorArgument("{ItemTitle}")
})

// the nested elements are used as ordinary elements
step("02", checkElementValue(itemListPage.itemByTitle.title, "{ItemTitle}") {
    locatorArgument("{ItemTitle}")
})
step("03", isExist(itemListPage.itemByTitle.value) {
    locatorArgument("{ItemTitle}")
})

// the element with a fixed locator needs no argument
step("04", click(itemListPage.firstItem))
step("05", checkElementValue(itemListPage.firstItem.subtitle, "12.5"))
```

Notes:

- the nested elements of a parameterized element keep the placeholder in their own locator, so the argument
  is passed in every call of every element used: `itemByTitle` and `itemByTitle.title` are two elements and
  each call takes its own `locatorArgument(...)`; the value is the same for both, because the parameter is
  the same;
- the argument is replaced in the order of the placeholders: an element with one `%s` takes one argument, an
  element with two placeholders takes two;
- the constructor of a parameterized element is not a page object: it only builds the locators, the elements
  of a page are created in the page object or in its list;
- the same approach works for a group of elements with a common locator and a name of the group: the
  constructor takes the locator of the group and the nested elements append their part of the locator to it;
- the locator is formatted by `String.format` when the element is used, so a literal percent sign of the
  text of the locator is written as `%%`;
- a parameterized element is used with the element-based actions only: the deprecated name-based calls take
  the names of `PageData.elements`.

## The name-based page API

The actions accept an element object, so a page object is enough for a test. The actions also accept the
name of an element: this API is deprecated and kept for compatibility with the existing tests. It needs the
list of elements of the page in `PageData.elements`:

```kotlin
class LoginPage : PageElements() {
    init {
        element("LoginEdit", "#user-name", LocatorType.CSS_SELECTOR)
        element("PasswordEdit", "#password", LocatorType.CSS_SELECTOR)
        element("LoginButton", "#login-button", LocatorType.ID)

        // Nested elements of a group: the locator of a child is appended to the locator of the parent
        element("Toolbar", "//div[contains(@class,'toolbar')]") {
            element("CloseButton", "//button[contains(@class,'close')]")
        }
    }
}
```

```kotlin
val loginPage = PageData(
    pageName = "Login",
    identifier = Locator("#login-button", LocatorType.ID),
    elements = LoginPage().getElements()
)

// the deprecated name-based call
step("01", click("LoginButton"))
// the recommended call
step("02", click(loginPageObject.loginButton))
```

Notes:

- `PageElements` collects elements and their groups: `element(name, locator, locatorType, displayName,
  maxSize, allowedChars, pattern, function)` adds an element, the `function` block adds nested elements;
- nested elements are supported only for XPath locators, for another type the warning `Nested elements are
  supported only when using XPath` is written to the log and the nested elements are skipped;
- a duplicate name is written with the warning `An element named '...' already exists`, the first element
  with the name is kept;
- the deprecated calls need the current page of the test: it is set by `openBrowser`, `setPage` and
  `checkLoadPage`, an absent page makes the step `BROKEN` with the message `The current page is not set`;
- the deprecated calls are marked with `@Deprecated`, the name-based variant of `setValueToStorage` is an
  exception: it is not marked as deprecated.

## The test storage

The test storage is a map of `name -> value` of the current test. The values are written by the actions
`setValueToStorage`, `importUser`, `executeSql` and `getUrlValue` and are read by `{name}` placeholders in
the parameters of the following actions:

```kotlin
step("01", setValueToStorage("UserName", "alex"))
step("02", setFieldValue(formPage.nameEdit, "{UserName}"))
step("03", checkElementValue(formPage.nameLabel, "{UserName}"))
step("04", setValueToStorage("FullName", "{UserName} Smith"))
```

Notes:

- the placeholders are replaced in the values of the action parameters: `setFieldValue`,
  `checkElementValue`, `setSelectValue`, `executeSql`, `executeJavaScript`, `setUrlArgument`,
  `addUrlParameter`, `uploadFile` and in the arguments of `locatorArgument`; the locator string of an
  `Element` itself is not processed;
- `setValueToStorage` processes the value with the placeholders as well, so a value can be built from other
  values;
- an unknown placeholder is kept as is: `{Unknown}` stays `{Unknown}`;
- the values of the storage are available in all the steps of the test, including `before` and `after`, and
  are cleared after the test;
- the storage of a test is visible to the thread of the test only, the tests do not share values;
- a value can be read in the code of the test: `storage.ValueStorage.getValue("UserName")`;
- a SQL file and a JavaScript file are processed by their own parameters (`sqlFileParameter`,
  `jsFileParameter`), not by the placeholders of the storage.

## Statuses and how the test stops

| Status | Meaning |
|--------|---------|
| `PASSED` | The step is done |
| `FAILED` | The check of the step did not pass: an element is missing, a value does not match |
| `BROKEN` | The step could not be performed: an exception, an empty locator, a missing baseline |

Notes:

- the status of a composite step is the worst status of its steps, `FAILED` is worse than `BROKEN`, `BROKEN`
  is worse than `PASSED`;
- the status of the test is the worst status of all its steps, an optional step also changes the status of
  the test;
- a failed required step of the `steps` block throws the internal error of the test, the test stops its
  steps and goes to `after`;
- a failed step of `before` stops the steps of the test and goes to `after`;
- a step that compares screenshots is the exception: its failure does not stop the test, the test goes on;
- an operation that the driver does not implement (`NotImplementedError`) is an `Error`: it is not converted
  to a `BROKEN` step, the test is aborted at that point, the reporters are finished and the other tests of
  the run continue;
- an unexpected exception in the code of a test inside a step or inside a block of a composite step is
  reported as a `BROKEN` step, the step is closed and `after` is still executed; an exception outside a
  step (for example in `execute` before the first step) still aborts the test;
- a call of `step`, `before` or `after` outside the phase of the execution of the scenario — before the
  start of the test and after its end, including a helper called in `init` — fails with
  `IllegalStateException` that names `override fun execute()`;
- the run is over when all the threads are finished, the runner does not change its exit code because of
  failed tests.

## Logging

The framework writes to the console only, the level of the console log is set by `Main.consoleLogLevel`:

```json
{
  "Main": {
    "consoleLogLevel": "INFO"
  }
}
```

Every step is written to the console with its status and its identifier:

```
2026-12-20 09:38:51.767 [#01] PASSED --> TEST_01.01 : Clicking on the element "Login"
```

Notes:

- the lines of the framework have the time, the identifier of the thread, the level and the source in
  square brackets: `... INFO --> [MainConfig] Session ID: ...`;
- the lines of the steps have no level, they show the status, the identifier of the step and its name;
- the level changes only the lines of the framework: the lines of the steps are written always;
- `DEBUG` prints the reading of the configuration and the details of the encoding of the screenshots, it is
  useful while the configuration is prepared, `ERROR` keeps the log almost empty.
