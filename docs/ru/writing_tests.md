[English](../en/writing_tests.md) | **Русский**

# Написание тестов

Это руководство описывает, как пишется тест: структура класса теста, шаги, page objects и хранилище теста.
Список действий — в [actions.md](actions.md), конфигурация — в
[config_example.md](config_example.md).

## Contents (Содержание)

- [Структура проекта с тестами](#структура-проекта-с-тестами)
- [Класс теста](#класс-теста)
- [Шаги](#шаги)
- [Части теста: before, steps, after](#части-теста-before-steps-after)
- [Опциональные шаги и составные шаги](#опциональные-шаги-и-составные-шаги)
- [Переиспользуемые шаги](#переиспользуемые-шаги)
- [Page objects](#page-objects)
- [Описание страницы: PageData](#описание-страницы-pagedata)
- [Элементы](#элементы)
- [Локаторы](#локаторы)
- [Параметризованные элементы](#параметризованные-элементы)
- [API страницы по именам](#api-страницы-по-именам)
- [Хранилище теста](#хранилище-теста)
- [Статусы и как останавливается тест](#статусы-и-как-останавливается-тест)
- [Логирование](#логирование)

## Структура проекта с тестами

Модуль с тестами — это модуль Gradle с плагинами `kotlin("jvm")` и `application`, зависимостью от `:core` и
главным классом `MainKt`. Версия плагина Kotlin 2.5.0 задана в каталоге версий
`gradle/libs.versions.toml`, поэтому модуль подключает плагин через алиас:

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

Модуль содержит:

| Путь | Содержимое |
|------|------------|
| `src/main/kotlin/TestList.kt` | Список тестов для запуска, имя задаётся параметром `Main.testSource` |
| `src/main/kotlin/tests/` | Классы тестов и функции их шагов |
| `src/main/kotlin/pages/` | Page objects и списки страниц |
| `src/main/kotlin/users/` | Тестовые пользователи, когда они используются как константы кода |
| `src/main/resources/configuration.json` | Файл конфигурации, читается из classpath |
| `src/main/resources/sql/` | SQL-файлы для `executeSql` |
| `src/main/resources/js/` | Файлы JavaScript для `executeJavaScript` и для настроек скриншотов |

Список тестов — это класс, реализующий `test.TestList`:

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

Порядок классов в списке — это порядок, в котором они передаются в пул потоков, параллельность задаётся
параметром `Main.threads` и аргументом `-threads`.

## Класс теста

Тест — это класс, наследующий `test.TestBuilder`. Метаданные теста объявляются аннотациями над классом, а сценарий теста пишется в `execute`:

```kotlin
@TestCase(id = "TEST_01", name = "Login and logout")
@TestSuite("Authentication", "User Login")
@TestTags("smoke", "regression")
@Allure(id = "101", description = "User Login/Logout Direct Test", severity = SeverityLevel.BLOCKER)
class LoginAndLogoutTest : TestBuilder() {
    override fun execute() {
        // содержимое теста
    }
}
```

- `@TestCase` обязательна: идентификатор используется в отчёте, в именах файлов скриншотов и в файле
  CSV, имя показывается в отчёте; идентификатор и имя не должны быть пустыми, а идентификатор должен быть
  уникальным в пределах списка тестов;
- `@TestSuite` — путь разделов теста, от верхнего раздела к нижнему: по нему раннер фильтрует тесты, а
  репортёр может отобразить уровни на иерархию своего отчёта (так делает репортёр Allure, см.
  [reporter_usage.md](reporter_usage.md)); допускается не больше 10 уровней;
- `@TestTags` — теги теста: по ним раннер фильтрует тесты, тег сравнивается без учёта регистра, пробелы по
  краям обрезаются, а дубликаты удаляются;
- `@Allure` — метаданные отчёта Allure: `id`, `epic`, `feature`, `story`, `description`, `severity`,
  `tmsLink`, `issue` и ссылки; пустое значение означает «не задано»;
- `@DisabledTest(reason = "...")` отключает тест: тест не создаётся и не запускается, а причина печатается
  в списке отключённых тестов;
- сценарий теста пишется в `override fun execute()`: шаги разрешены только там;
- у класса должен быть конструктор без параметров, раннер создаёт его рефлексией;
- поля класса доступны во всех блоках теста.

## Шаги

Шаг создаётся функцией `step`. Есть две формы:

```kotlin
// Шаг с действием: действие выполняется сразу, а его результат — результат шага
step("01", click(loginPage.loginButton))

// Составной шаг с вложенными шагами
step("01", "Login and logout") {
    step("01", setFieldValue(loginPage.usernameEdit, "{user_login}"))
    step("02", setFieldValue(loginPage.passwordEdit, "{user_password}"))
    step("03", click(loginPage.loginButton))
}
```

Вложенные шаги вызываются в теле составного шага: неуспех обязательного вложенного шага останавливает
остальные вложенные шаги шага, а блок `after` шага всё равно выполняется.

Шаг по умолчанию обязательный: шаг со статусом `FAILED` или `BROKEN` останавливает тест. Параметр `optional`
у `step(...)` делает шаг опциональным:

```kotlin
// Опциональный составной шаг
step("02", "Negative case", optional = true) {
    step("01", click(loginPage.loginButton))
}

// Опциональный шаг с действием
step("03", checkElementValue(loginPage.errorMessage, "Invalid credentials"), optional = true)
```

Идентификатор шага — это часть пути шага в отчёте: идентификатор теста и следующие за ним идентификаторы
родительских шагов, например `TEST_01.01.03`. Идентификаторы должны быть уникальны среди шагов одного
родителя, повтор записывается с предупреждением `Duplicate step ID` в логе.

Имя шага — это имя действия по умолчанию (например `Clicking on the element "Login"`), оно строится из
действия и его параметров. Имя задаётся параметром `name` у `step(...)`:

```kotlin
step("01", checkLoadPage(loginPage), name = "Stayed on the login page")
```

Параметр `name` у `step(...)` используется только для шага этого вызова и по умолчанию пуст, поэтому шаг без
параметра сохраняет имя действия по умолчанию. Пустое значение тоже означает отсутствие имени, а значение
используется так, как записано: начальные и конечные пробелы сохраняются.

Параметры действия задаются в блоке действия:

```kotlin
step("01", isExist(loginPage.errorMessage) {
    waitAtMostMillis = 0
})
```

## Части теста: before, steps, after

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

| Блок | Когда выполняется | Что происходит, когда обязательный шаг неуспешен |
|------|-------------------|--------------------------------------------------|
| `before { }` | Перед шагами теста | Шаги теста пропускаются, `after` всё равно выполняется |
| шаги теста | Шаги теста | Остальные шаги пропускаются, `after` всё равно выполняется |
| `after { }` | После шагов теста, всегда | Ничего, тест завершён |

Примечания:

- блоки — это обычный код, который выполняется один за другим, `before`, шаги теста и `after` не являются
  отдельными фазами раннера: открытая сессия браузера, страница и значения хранилища теста одни и те же для
  всех трёх блоков;
- шаги `before` и `after` **не** добавляются в отчёты, когда они успешны, добавляется только неуспешный шаг
  `before` или `after`; шаги самого теста добавляются всегда;
- шаги `before` и `after` всё равно пишутся в консольный лог;
- открытая сессия драйвера закрывается вызовом `closeBrowser` или `closeApp` в `after`: когда сессия остаётся
  открытой, следующий тест в том же потоке закрывает её с предупреждением `An open driver session was detected.
  It will be closed.`

## Опциональные шаги и составные шаги

Неуспех обязательного шага останавливает тест. Опциональный шаг — нет:

```kotlin
step("01", setFieldValue(loginPage.usernameEdit, "{user_login}"))

step("02", "Negative case", optional = true) {
    step("01", click(loginPage.loginButton))
    step("02", checkElementValue(loginPage.errorMessage, "Invalid credentials"))
}

// тест продолжается после опционального шага
step("03", click(loginPage.loginButton))
```

Примечания:

- параметр `optional` у `step(...)` делает шаг опциональным: шаг со статусом `FAILED` или `BROKEN`
  записывается в отчёт, а тест продолжается вместо остановки; статус теста всё равно остаётся худшим статусом
  его шагов, поэтому неуспешный опциональный шаг делает тест неуспешным;
- параметр `optional` у составного шага делает опциональным весь составной шаг: шаги внутри него по-прежнему
  останавливают составной шаг, но тест продолжается;
- параметр `optional` у шага с действием делает опциональным это действие:
  `step("04", checkElementValue(loginPage.errorMessage, "Invalid credentials"), optional = true)`;
- вложенные шаги составного шага останавливаются на первом неуспехе, следующие вложенные шаги не выполняются;
- шаги пропущенной части в отчёт не записываются вовсе: они не выполнялись.

Вложенные шаги вызываются в теле составного шага, а опциональность шага — это параметр `optional` у
`step(...)`:

```kotlin
// вложенные шаги вызываются в теле составного шага, шаг опционален параметром
step("02", "Negative case", optional = true) {
    step("01", click(loginPage.loginButton))
}
```

Атомарный шаг принимает тот же параметр: `step("04", checkElementValue(loginPage.errorMessage, "Invalid
credentials"), optional = true)` делает действие опциональным.

## Переиспользуемые шаги

Группа шагов, которую используют несколько тестов, — это функция, расширяющая `TestBuilder`:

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

Функция вызывается внутри составного шага, поэтому её шаги получают свою часть пути шага:

```kotlin
step("01", "Login", optional = true) {
    login("{user_login}", "{user_password}")
}
```

Идентификаторы шагов переиспользуемой функции всегда `01`, `02`, ...: путь шага уникален благодаря
идентификатору составного шага, поэтому одну и ту же функцию можно вызвать несколько раз в одном тесте.

Данные передаются в переиспользуемый шаг либо параметром, либо через хранилище теста:

```kotlin
fun TestBuilder.selectProduct(productName: String) {
    step("01", click(productsPage.productItem) {
        locatorArgument(productName)
    })
}
```

## Page objects

Page object — это класс, наследующий `test.page.Page` и хранящий элементы страницы:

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

Данные страницы описывают саму страницу и создаются один раз в списке страниц:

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

Действия страницы вызываются через page object:

```kotlin
step("01", openBrowser(loginPage))
step("02", checkLoadPage(loginPage))
step("03", click(loginPage.loginButton))
```

Примечания:

- страница, переданная в `openBrowser`, `setPage` или `checkLoadPage`, становится текущей страницей теста;
- сам page object — обычный класс: он может содержать `PageData` и набор `Element`, но не должен содержать шаги
  теста;
- page objects создаются один раз на весь запуск, они общие для потоков тестов, поэтому page object не должен
  хранить состояние теста.

## Описание страницы: PageData

| Параметр | Обязательный | Описание |
|----------|:------------:|----------|
| `pageName` | ✅ | Имя страницы, оно используется в именах шагов и в отчёте |
| `urlPath` | ❌ | Путь страницы, добавляемый к `WebDriver.url`, например `inventory.html` или `product/{productId}`; пустая строка открывает базовый URL |
| `identifier` | ❌ | Локатор, который пережидает `checkLoadPage` |
| `description` | ❌ | Свободный текст о странице |
| `elements` | ❌ | Элементы страницы для API страницы по именам, см. [API страницы по именам](#api-страницы-по-именам) |
| `workArea` | ❌ | Локатор области, которая попадает на скриншот, когда шаг не задаёт свою область |
| `ignoredElements` | ❌ | Локаторы, игнорируемые при сравнении скриншотов |
| `ignoredRectangles` | ❌ | Прямоугольники, игнорируемые при сравнении скриншотов |
| `waitTimeBeforeScreenshot` | ❌ | Пауза в миллисекундах перед скриншотом страницы |

URL страницы разрешается относительно `WebDriver.url` через `URI.resolve`, поэтому относительный `urlPath`
дописывается к пути базового URL. Плейсхолдер `{argument}` пути заменяется параметром `setUrlArgument`
действия `setPage`; незаменённый плейсхолдер обрезает URL на этом плейсхолдере, поэтому страница с аргументами
открывается только при передаче всех аргументов.

## Элементы

Элемент создаётся через `test.page.Element`:

```kotlin
val loginButton = Element(
    locator = Locator("//button[@id='login']"),
    displayName = "Login",
    maxSize = 18,
    allowedChars = "0-9+()-",
    pattern = "\\+7\\(\\d{3}\\)-\\d{3}-\\d{2}-\\d{2}"
)
```

| Параметр | По умолчанию | Описание |
|----------|--------------|----------|
| `locator` | — | Локатор элемента |
| `displayName` | — | Имя элемента в именах шагов и в отчёте |
| `maxSize` | `null` | Максимальная длина значения, используется `checkInputField` |
| `allowedChars` | `null` | Разрешённые символы, используется `checkInputField` |
| `pattern` | `null` | Шаблон значения, используется `checkInputField` |

## Локаторы

Локатор создаётся через `test.element.Locator(value, type, ignoreVisibility)`:

| Параметр | По умолчанию | Описание |
|----------|--------------|----------|
| `value` | — | Текст локатора в формате его типа |
| `type` | `null`, используется XPath | Тип локатора, одно из значений `test.element.LocatorType` |
| `ignoreVisibility` | `false` | Пропускает проверку видимости элемента в вебе и iOS |

`LocatorType` — это перечисление поддерживаемых видов локаторов. Тип проверяется драйвером, который ищет
элемент: тип, не поддерживаемый драйвером, выбрасывает `UnsupportedOperationException` внутри действия, поэтому
шаг становится `BROKEN`.

| `LocatorType` | Драйвер | Что является значением | Пример |
|---------------|---------|------------------------|--------|
| `XPATH` | веб, Android, iOS | Выражение XPath | `//button[@id='login']` |
| `CSS_SELECTOR` | веб | CSS-селектор | `#login-form input[name='login']` |
| `CLASS_NAME` | веб, Android, iOS | Имя CSS-класса в вебе, имя класса Android или тип элемента iOS | `login-button` |
| `ID` | веб, Android, iOS | Атрибут `id` в вебе, `resource-id` в Android, `name` элемента в iOS | `login-button` |
| `ACCESSIBILITY_ID` | Android, iOS | Идентификатор доступности элемента | `loginButton` |
| `ANDROID_UI_AUTOMATOR` | Android | Выражение Android UI Automator | `new UiSelector().text("Login")` |
| `ANDROID_CLASS_CHAIN` | Android | Выражение Android class chain | ``**/android.widget.TextView[`text == "Login"`]`` |
| `ANDROID_PREDICATE_STRING` | Android | Строка-предикат Android | `text == "Login"` |
| `IOS_CLASS_CHAIN` | iOS | Выражение iOS class chain | ``**/XCUIElementTypeButton[`label == "Login"`]`` |
| `IOS_PREDICATE_STRING` | iOS | Строка-предикат iOS | `type == 'XCUIElementTypeButton' AND label == 'Login'` |

`XPATH` — тип по умолчанию: `Locator(value)` и `Locator(value, LocatorType.XPATH)` — одно и то же. Значения
перечисления используются и в отчётах, и в сообщениях об ошибках: `XPath`, `CSS Selector`, `Class Name`, `ID`,
`Accessibility ID`, `Android UI Automator`, `Android Class Chain`, `Android Predicate String`,
`iOS Class Chain`, `iOS Predicate String`.

Примеры для веба:

```kotlin
// XPath, тип можно не указывать
val loginButton = Element(Locator("//button[@id='login']"), displayName = "Login")

// CSS-селектор
val search = Element(Locator("#search-form input[name='query']", LocatorType.CSS_SELECTOR),
    displayName = "Search field")

// Имя класса CSS-класса
val fieldError = Element(Locator("input-error", LocatorType.CLASS_NAME), displayName = "Field error")

// Id элемента
val loginForm = Element(Locator("login-form", LocatorType.ID), displayName = "Login form")

// Элемент с плейсхолдером и заданным типом
val row = Element(
    locator = Locator("//tr[td[@class='row-name' and text()='%s']]", LocatorType.XPATH),
    displayName = "Row by name"
)

step("01", click(row) {
    locatorArgument("{RowName}")
})
```

Примеры для Android:

```kotlin
// Id: resource-id элемента
val loginButton = Element(Locator("com.example.app:id/login", LocatorType.ID), displayName = "Login")

// Имя класса: имя класса Android элемента
val title = Element(Locator("android.widget.TextView", LocatorType.CLASS_NAME),
    displayName = "Screen title")

// Идентификатор доступности
val closeButton = Element(Locator("closeButton", LocatorType.ACCESSIBILITY_ID),
    displayName = "Close")

// Android UI Automator: выражение языка UI Automator
val byText = Element(
    Locator("new UiSelector().text(\"Login\")", LocatorType.ANDROID_UI_AUTOMATOR),
    displayName = "Button by text"
)
```

Примеры для iOS:

```kotlin
// Id: имя элемента
val loginButton = Element(Locator("loginButton", LocatorType.ID), displayName = "Login")

// Имя класса: XCUIElementType элемента
val title = Element(Locator("XCUIElementTypeStaticText", LocatorType.CLASS_NAME),
    displayName = "Screen title")

// Идентификатор доступности
val closeButton = Element(Locator("closeButton", LocatorType.ACCESSIBILITY_ID),
    displayName = "Close")

// iOS class chain: выражение цепочки классов
val byText = Element(
    Locator("**/XCUIElementTypeButton[`label == \"Login\"`]", LocatorType.IOS_CLASS_CHAIN),
    displayName = "Button by label"
)

// iOS predicate string: выражение строки-предиката
val byLabel = Element(
    Locator("type == 'XCUIElementTypeButton' AND label == 'Login'", LocatorType.IOS_PREDICATE_STRING),
    displayName = "Button by label"
)
```

Примечания:

- тип не угадывается по значению: CSS-селектор без `LocatorType.CSS_SELECTOR` трактуется как выражение XPath,
  и поиск падает;
- проверка видимости пропускается через `Locator(value, type, ignoreVisibility = true)` в вебе и iOS, драйвер
  Android вообще не проверяет видимость элементов, см. [Локаторы](actions.md#локаторы);
- локатор форматируется через `String.format`, поэтому `%s` — это плейсхолдер, а знак процента, который нужно
  сохранить, пишется как `%%`;
- `Element` — это обычное описание локатора и имени: он не хранит состояния, поэтому один и тот же объект можно
  использовать в нескольких тестах в разных потоках.

## Параметризованные элементы

У элемента списка обычно есть локатор с плейсхолдером `%s` и несколько вложенных элементов внутри него. Такой
элемент — это класс, наследующий `Element`: конструктор принимает текст локатора, а вложенные элементы строятся
из того же текста:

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

Элементы страницы создаются один раз, плейсхолдер остаётся в локаторе:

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

Аргумент плейсхолдера передаётся в каждом вызове элемента, поэтому локатор элемента и локаторы его вложенных
элементов получают одно и то же значение:

```kotlin
// элемент списка ищется по его заголовку
step("01", click(itemListPage.itemByTitle) {
    locatorArgument("{ItemTitle}")
})

// вложенные элементы используются как обычные элементы
step("02", checkElementValue(itemListPage.itemByTitle.title, "{ItemTitle}") {
    locatorArgument("{ItemTitle}")
})
step("03", isExist(itemListPage.itemByTitle.value) {
    locatorArgument("{ItemTitle}")
})

// элементу с фиксированным локатором аргумент не нужен
step("04", click(itemListPage.firstItem))
step("05", checkElementValue(itemListPage.firstItem.subtitle, "12.5"))
```

Примечания:

- вложенные элементы параметризованного элемента сохраняют плейсхолдер в своём локаторе, поэтому аргумент
  передаётся в каждом вызове каждого используемого элемента: `itemByTitle` и `itemByTitle.title` — два
  элемента, и каждый вызов берёт свой `locatorArgument(...)`; значение для обоих одно и то же, потому что
  параметр один и тот же;
- аргумент заменяется в порядке плейсхолдеров: элемент с одним `%s` берёт один аргумент, элемент с двумя
  плейсхолдерами — два;
- конструктор параметризованного элемента — не page object: он только строит локаторы, элементы страницы
  создаются в page object или в его списке;
- тот же подход работает для группы элементов с общим локатором и именем группы: конструктор принимает локатор
  группы, а вложенные элементы дописывают к нему свою часть локатора;
- локатор форматируется через `String.format`, когда элемент используется, поэтому буквальный знак процента в
  тексте локатора пишется как `%%`;
- параметризованный элемент используется только с действиями по элементам: устаревшие вызовы по именам берут
  имена из `PageData.elements`.

## API страницы по именам

Действия принимают объект элемента, поэтому для теста достаточно page object. Действия принимают и имя
элемента: это API устарело и сохранено для совместимости с существующими тестами. Ему нужен список элементов
страницы в `PageData.elements`:

```kotlin
class LoginPage : PageElements() {
    init {
        element("LoginEdit", "#user-name", LocatorType.CSS_SELECTOR)
        element("PasswordEdit", "#password", LocatorType.CSS_SELECTOR)
        element("LoginButton", "#login-button", LocatorType.ID)

        // Вложенные элементы группы: локатор дочернего элемента дописывается к локатору родителя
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

// устаревший вызов по имени
step("01", click("LoginButton"))
// рекомендуемый вызов
step("02", click(loginPageObject.loginButton))
```

Примечания:

- `PageElements` собирает элементы и их группы: `element(name, locator, locatorType, displayName, maxSize,
  allowedChars, pattern, function)` добавляет элемент, блок `function` добавляет вложенные элементы;
- вложенные элементы поддерживаются только для локаторов XPath, для другого типа в лог записывается
  предупреждение `Nested elements are supported only when using XPath`, а вложенные элементы пропускаются;
- повторяющееся имя записывается с предупреждением `An element named '...' already exists`, сохраняется первый
  элемент с этим именем;
- устаревшим вызовам нужна текущая страница теста: её задают `openBrowser`, `setPage` и `checkLoadPage`,
  отсутствующая страница делает шаг `BROKEN` с сообщением `The current page is not set`;
- устаревшие вызовы помечены `@Deprecated`, вариант `setValueToStorage` по имени — исключение: он не помечен
  как устаревший.

## Хранилище теста

Хранилище теста — это словарь `name -> value` текущего теста. Значения записывают действия `setValueToStorage`,
`importUser`, `executeSql` и `getUrlValue`, а читают их плейсхолдеры `{name}` в параметрах следующих действий:

```kotlin
step("01", setValueToStorage("UserName", "alex"))
step("02", setFieldValue(formPage.nameEdit, "{UserName}"))
step("03", checkElementValue(formPage.nameLabel, "{UserName}"))
step("04", setValueToStorage("FullName", "{UserName} Smith"))
```

Примечания:

- плейсхолдеры заменяются в значениях параметров действий: `setFieldValue`, `checkElementValue`,
  `setSelectValue`, `executeSql`, `executeJavaScript`, `setUrlArgument`, `addUrlParameter`, `uploadFile` и в
  аргументах `locatorArgument`; сама строка локатора `Element` не обрабатывается;
- `setValueToStorage` тоже обрабатывает значение плейсхолдерами, поэтому значение можно построить из других
  значений;
- неизвестный плейсхолдер остаётся как есть: `{Unknown}` остаётся `{Unknown}`;
- значения хранилища доступны во всех шагах теста, включая `before` и `after`, и очищаются после теста;
- хранилище теста видно только потоку этого теста, тесты не разделяют значения;
- значение можно прочитать в коде теста: `storage.ValueStorage.getValue("UserName")`;
- SQL-файл и файл JavaScript обрабатываются своими параметрами (`sqlFileParameter`, `jsFileParameter`), а не
  плейсхолдерами хранилища.

## Статусы и как останавливается тест

| Статус | Значение |
|--------|----------|
| `PASSED` | Шаг выполнен |
| `FAILED` | Проверка шага не прошла: элемент отсутствует, значение не совпадает |
| `BROKEN` | Шаг выполнить не удалось: исключение, пустой локатор, отсутствующий эталон |

Примечания:

- статус составного шага — худший статус его шагов, `FAILED` хуже `BROKEN`, `BROKEN` хуже `PASSED`;
- статус теста — худший статус всех его шагов, опциональный шаг тоже меняет статус теста;
- неуспешный обязательный шаг блока `steps` выбрасывает внутреннюю ошибку теста, тест останавливает свои шаги и
  переходит к `after`;
- неуспешный шаг `before` останавливает шаги теста и переходит к `after`;
- шаг, сравнивающий скриншоты, — исключение: его неуспех не останавливает тест, тест продолжается;
- операция, которую драйвер не реализует (`NotImplementedError`), — это `Error`: она не преобразуется в шаг
  `BROKEN`, тест прерывается в этом месте, репортёры завершаются, а остальные тесты запуска продолжают
  выполняться;
- неожиданное исключение в коде теста внутри шага или внутри блока составного шага сообщается как шаг `BROKEN`,
  шаг закрывается, а `after` всё равно выполняется; исключение вне шага (например в `execute` до первого шага)
  всё равно прерывает тест;
- вызов `step`, `before` или `after` вне фазы выполнения сценария — до старта теста и после его завершения, в
  том числе из хелпера, вызванного в `init`, — завершается с `IllegalStateException`, в сообщении которой
  названо `override fun execute()`;
- запуск завершается, когда завершены все потоки, раннер не меняет код возврата из-за неуспешных тестов.

## Логирование

Фреймворк пишет только в консоль, уровень консольного лога задаётся параметром `Main.consoleLogLevel`:

```json
{
  "Main": {
    "consoleLogLevel": "INFO"
  }
}
```

Каждый шаг пишется в консоль со своим статусом и своим идентификатором:

```
2026-12-20 09:38:51.767 [#01] PASSED --> TEST_01.01 : Clicking on the element "Login"
```

Примечания:

- строки фреймворка содержат время, идентификатор потока, уровень и источник в квадратных скобках:
  `... INFO --> [MainConfig] Session ID: ...`;
- у строк шагов нет уровня, они показывают статус, идентификатор шага и его имя;
- уровень меняет только строки фреймворка: строки шагов пишутся всегда;
- `DEBUG` печатает чтение конфигурации и подробности кодирования скриншотов, он полезен, пока готовится
  конфигурация, `ERROR` оставляет лог почти пустым.
