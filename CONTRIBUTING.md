# Contributing

Thank you for the interest in DSTestRunner. This document describes how to build the project, how the code
is organised and what a change should look like.

## Contents

- [Before you start](#before-you-start)
- [Build and run](#build-and-run)
- [Structure of the project](#structure-of-the-project)
- [Code style](#code-style)
- [Adding an action](#adding-an-action)
- [Adding a configuration parameter](#adding-a-configuration-parameter)
- [Messages and localization](#messages-and-localization)
- [Documentation](#documentation)
- [Commit and pull request](#commit-and-pull-request)

## Before you start

- the project is built with JDK 21, Gradle 9.9.4 is taken by the wrapper, Kotlin 2.5.0 is set in the
  `gradle/libs.versions.toml` version catalog;
- the unit tests of the framework are in the test source set of the `core` module and run with JUnit 6:
  `./gradlew :core:test`;
- the example tests of `example-web-tests` are the place for the checks of the web driver, a module with
  the tests of a mobile application can be added to the workspace for the checks of a mobile driver;
- a change of the behaviour of the runner is written to the documentation.

## Build and run

```shell
# build all modules
./gradlew build

# compile the framework only
./gradlew :core:compileKotlin

# run the example web tests
./gradlew :example-web-tests:run
```

The example tests need the Selenium server at the address of `WebDriver.remoteAddress` and the
`WebDriver.url` of the site under test, see the configuration of the module.

The distribution of the framework is built by the `application` plugin of the `core` module:

```shell
./gradlew :core:installDist
./core/build/install/core/bin/core -configuration=configuration.json
```

## Structure of the project

| Package | Contents |
|---------|----------|
| `action` | The action interfaces, `ActionData`, `ActionResult`, `ActionStatus`, the comparison data |
| `action.actions` | The actions of all platforms: `click`, `setFieldValue`, `checkLoadPage`, `waitTime` and others |
| `action.actions.web` | The actions of the web browser |
| `action.actions.mobile` | The actions of the mobile application |
| `action.helper` | The helpers of the actions: the element of the current page, the direction of a swipe |
| `config` | The configuration of the runner, a class for every block of the file |
| `config.reporter` | The configuration of the reporters |
| `driver` | The `Driver` interface, the session of the driver, a driver for every platform |
| `logger` | The console logger of the framework and of the steps |
| `reporter` | The `ReportReceiver` contract, the emitter of the events and the reporters |
| `storage` | The test storage, the current page, the parameters of the session |
| `test` | `TestBuilder` with `execute()`, the metadata annotations (`@TestCase`, `@TestSuite`, `@TestTags`, `@DisabledTest`), `TestList`, the pages and the elements |
| `utils` | The images, the resources, the strings |

The rules of the layers:

- an action is a class that implements `Action` and a function that creates its `ActionData`; the action
  takes the driver through `DriverSession`, the values through `ValueStorage`, the settings through the
  configuration classes;
- a driver implements `Driver` and does not know about the actions, the reporters or the configuration of the
  tests, it reads only the configuration of the driver and the screenshot settings;
- a reporter implements `ReportReceiver` and receives the metadata of the test and the events of the
  steps from `ReportEmitter`; it does not call the actions or the driver;
- the configuration classes read their block of the file in `load` and do their side effects in `prepare`,
  the phase that runs after the parameters of the run are known.

## Code style

- four spaces for indentation, the line length of the existing code is about 120 characters;
- the files of the `core` module start with the Apache 2.0 header of the project, the year of the first
  publication is kept, a new file uses the current year;
- the names of the actions are in the imperative: `click`, `setFieldValue`, `checkLoadPage`; the class of an
  action is the name with the `Action` suffix;
- the names of the parameters of the configuration repeat the names of the fields: `pageLoadTimeout`,
  `baselineScreenshotDir`, `errorScreenshotFormat`;
- a function of the code that is used more than once in the module is a helper of `utils` or `driver`, the
  private functions are `private fun`;
- the comments explain the reason of the code, not the code itself: the existing code uses the comments for
  the invariants of the data, see the `saveSteps` of the `DatabaseReporter`;
- a message that is shown to the user is read through `Localization`, the message that only the developer
  reads is written in the log directly.

## Adding an action

1. Create the class of the action in the package of its platform: `action.actions`, `action.actions.web` or
   `action.actions.mobile`. The class extends `ElementAction` when it works with an element of the page, or
   `BaseAction` otherwise; both are the heirs of `ActionReturn`, and the action returns the results
   through `pass()`, `fail(...)` and `broke(...)`:

   ```kotlin
   class MyAction(element: Element) : ElementAction(element) {

       override fun getName(): String {
           return Localization.get("MyAction.DefaultName", element.displayName)
       }

       override fun perform(): ActionResult {
           val locator = resolveLocator() ?: return brokeEmptyLocator()
           DriverSession.getSession().myOperation(locator)
           return pass()
       }

       override fun getParameters(): Map<String, Any> {
           return super.getParameters() + parameters {
               "myValue" to myValue
           }
       }
   }
   ```

   `perform()` is the body of the action: an exception that it throws is caught by `BaseAction`, so the step
   becomes broken with the message of the action and the trace of the exception. An action writes no block
   of the exception handling of its own, and an explicit `broke(...)` or `fail(...)` is used only for a check
   of the conditions of the step that throws nothing, for example an empty URL of a page. The key of the
   message about an error is built from the name of the class; an action whose message is stored under
   another key overrides `getErrorKey()` and returns that key.

   `ElementAction` keeps the element, resolves its locator with the arguments of the locator and adds
   `elementName` and `elementLocator` to the parameters of the step. An action of an element that has
   parameters of its own overrides `getParameters()` and adds them to `super.getParameters()`.

   The parameters are collected by the builder `parameters { }`: the values keep their own types, a null
   value and an empty collection are not added, and an element, a locator, a rectangle and an enumeration
   constant are normalized to their simple values. The keys of the parameters are written in `camelCase`; a
   key that the user sets in the configuration is kept as it is.

2. Add the function of the action: it runs the action through `runAction`, which measures the times of the
   step, applies the block of the action, executes the action, collects the parameters, resolves the name of
   the step and takes the screenshot of an action that implements `HasScreenshot`. The function carries the
   KDoc of the action: the description of what the action does and the `@param` tag for every parameter of
   the function, including `function`:

   ```kotlin
   /**
    * Performs the operation on the element [element].
    *
    * @param element the element to perform the operation on
    * @param function the block that configures the action before it runs
    */
   fun myAction(element: Element, function: (MyAction.() -> Unit)? = null): ActionData {
       return runAction(MyAction(element), function)
   }
   ```

3. Add the operation to the `Driver` interface: a method with a default implementation that throws
   `NotImplementedError`, the message is `Method not implemented for this driver instance`; implement the
   method in the drivers that support the action.
4. Add the messages: `MyAction.DefaultName` and `MyAction.GeneralError` to all files of the `l18n` resources.
5. Write the page of the action to `docs/en/actions/<name>.md` and add it to `docs/en/actions.md`: the tables of the
   groups, the table of the parameters and the list of the pages.
6. Add a step to an example test of the platform, when the action can be checked by an example.

## Adding a configuration parameter

1. Add the field to the class of the block in the `config` package and read it in `load` with the `has`
   check, so an absent parameter keeps the default value:

   ```kotlin
   if (screenshotConfig.has("myParameter"))
       myParameter = screenshotConfig.getInt("myParameter")
   ```

2. When the parameter has a non-trivial rule (a range, a set of values, a deprecated name), log a warning and
   keep the run going, as the `errorScreenshotFormat` and `errorScreenshotQuality` do.
3. Describe the parameter in `docs/en/config_example.md` in the table of its block, the example in the block
   when the block is small.
4. Describe the effect of the parameter in the document that owns the behaviour: the comparison in
   `docs/en/screenshots.md`, the reporters in `docs/en/reporter_usage.md`.

## Messages and localization

The texts of the steps and of the messages are in three files of `core/src/main/resources/l18n`:

| File | Language |
|------|----------|
| `lang.properties` | The default, English |
| `lang_en_US.properties` | English |
| `lang_ru_RU.properties` | Russian |

- the three files must have the same keys: a new key is added to all three files;
- the placeholders are written as `{0}`, `{1}`, they are filled by `MessageFormat`, so a single quote in the
  text must be doubled: `it''s`;
- the key names follow the class: `MyAction.DefaultName`, `MyAction.GeneralError`, `MyAction.OtherMessage`;
- the key of `CheckInputFieldAction` is `CheckFieldAction.*` in the existing files, keep the name of an
  existing key until it is renamed everywhere.

## Documentation

The documentation is a part of the change:

| Document | What it describes |
|----------|-------------------|
| [README.md](README.md) | The project, the requirements, the first run |
| [docs/en/config_example.md](docs/en/config_example.md) | Every block and every parameter of the configuration |
| [docs/en/actions.md](docs/en/actions.md) | The actions with their platforms and their parameters |
| `docs/en/actions/` | One page for every action |
| [docs/en/reporter_usage.md](docs/en/reporter_usage.md) | The reporters and their settings |
| [docs/en/writing_tests.md](docs/en/writing_tests.md) | How a test is written |
| [docs/en/screenshots.md](docs/en/screenshots.md) | The screenshots and the comparison of the images |
| [docs/en/troubleshooting.md](docs/en/troubleshooting.md) | The messages of the runner and what to do about them |

The rules of the documentation:

- the documentation is kept in two languages: English is the main language, the English files are
  `README.md` and `docs/en/**`, the Russian translation is `README.ru.md` and `docs/ru/**`; the examples
  are compiled code or the real configuration of `example-web-tests`;
- the translation is a mirror of the English files: a change of a file of `docs/en/**` or of `README.md`
  updates the corresponding file of `docs/ru/**` or `README.ru.md` in the same change, the switch of the
  languages in the first line and the relative links of the translated file are kept up to date;
- a name of a class, a package or a parameter in the text is in backticks: `Main.testSource`;
- the examples do not name the real projects of the customers, use `example.com` and `com.example.app`;
- a change of the behaviour updates the document that describes it.

## Commit and pull request

- a commit describes what changed and why: `feature: ...`, `fix: ...`, `improvement: ...` are the prefixes of
  the history of the project;
- a change of the framework is checked by `./gradlew build` and, when it touches a driver, by a run of the
  example tests of the platform;
- a pull request has the description of the changed behaviour and the list of the documents that are
  updated;
- only the example module of the project, `example-web-tests`, is a part of the repository: the tests of
  the customers and the tests of the real mobile applications are not added to it.
