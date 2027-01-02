[English](README.md) | **Русский**

# DSTestRunner

Фреймворк для написания и запуска автотестов: UI-тесты веб-приложений и мобильных приложений,
сравнение скриншотов и формирование отчётов о результатах.

Тесты пишутся на Kotlin как обычные классы, которые строятся через `TestBuilder`. Тест состоит из шагов
(`before`, `steps`, `after`), каждый шаг — это вызов действия, возвращающий результат, который записывается
в репортёры. Настройки раннер читает из файла конфигурации в формате JSON, который хранится в ресурсах
модуля с тестами.

## Contents (Содержание)

- [Возможности](#возможности)
- [Требования](#требования)
- [Структура проекта](#структура-проекта)
- [Быстрый старт](#быстрый-старт)
- [Конфигурация](#конфигурация)
- [Написание тестов](#написание-тестов)
- [Запуск тестов](#запуск-тестов)
- [Отчёты](#отчёты)
- [Скриншоты](#скриншоты)
- [Документация](#документация)
- [Примеры](#примеры)
- [Лицензия](#лицензия)

## Возможности

- Простое написание автотестов на Kotlin: page objects, составные шаги, опциональные шаги
- Сравнение скриншотов: эталонное, актуальное изображение и изображение с различиями, игнорируемые
  области, допустимое различие
- Поддержка тестирования веб-приложений в браузерах:
  - Google Chrome и браузеры на движке Chromium
  - Mozilla Firefox
  - Microsoft Edge
  - Safari
- Поддержка тестирования мобильных приложений:
  - Android
  - iOS
- Поддержка сохранения результатов в форматах:
  - Allure Report
  - CSV
  - База данных (PostgreSQL) приложения отчётов
- Несколько репортёров могут быть включены одновременно

## Требования

- JDK 19 или новее; проект собирается и проверяется на JDK 21. Java toolchain в сборочных скриптах не
  закреплён
- Gradle 9.9.4, скачивается автоматически обёрткой (`./gradlew`)
- Kotlin 2.5.0, версия плагина задана в каталоге версий `gradle/libs.versions.toml`
- Для веб-тестов: запущенный Selenium Remote WebDriver (Selenium Grid или standalone-сервер), потому что
  драйвер `driver.web.WebDriver` всегда подключается к `remoteAddress` из конфигурации
- Для мобильных тестов: запущенный сервер Appium, устройства или эмуляторы и их идентификаторы в конфигурации
- Для репортёра Database: база данных PostgreSQL со схемой, созданной приложением отчётов

Патченная библиотека AShot, используемая для скриншотов, уже включена в `core/libs`, дополнительные
загрузки не требуются.

## Структура проекта

```
DSTestRunner/
├── core/                  # фреймворк: действия, драйверы, репортёры, конфигурация, локализация
│   ├── libs/              # встроенные зависимости (патченный AShot)
│   └── src/main/kotlin/   # пакеты action/, config/, driver/, logger/, reporter/, storage/, test/, utils/
├── example-web-tests/     # примеры веб-тестов (page objects, список тестов, configuration.json)
├── docs/                  # документация
│   ├── en/                # документация на английском языке
│   │   └── actions/       # подробное описание отдельных действий
│   └── ru/                # документация на русском языке
│       └── actions/       # подробное описание отдельных действий
├── build.gradle.kts
├── settings.gradle.kts
└── gradlew
```

Модуль с тестами — это модуль Gradle с плагинами Kotlin и `application`. Он зависит от проекта `:core`,
имеет главный класс `MainKt` в сборочном скрипте и содержит:

- класс списка тестов, реализующий `test.TestList` и возвращающий тесты для запуска;
- классы тестов, наследующие `test.TestBuilder`;
- page objects (классы, наследующие `test.page.Page` с элементами `test.page.Element`);
- ресурсы: файл конфигурации (`configuration.json`), SQL-файлы (`sql/`), файлы JavaScript (`js/`).

## Быстрый старт

### 1. Файл конфигурации

Создайте `configuration.json` в `src/main/resources` модуля с тестами. Файл читается из classpath
(ресурсов), а не из файловой системы; имя `configuration.json` используется, когда аргумент
`-configuration` не передан.

Минимальная конфигурация для веб-тестов:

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

Блок `WebDriver` обязателен для `driver.web.WebDriver`; для мобильных тестов драйверы `driver.mobile.*`
используют вместо него блок `AppiumDriver`. Блоки `Screenshot`, `ChromeOptions`, `FirefoxOptions`,
`EdgeOptions`, `SafariOptions`, `PreloaderElements`, `DatabaseList`, `UserList` и блоки репортёров
необязательны и описаны в [docs/ru/config_example.md](docs/ru/config_example.md).

### 2. Список тестов

Параметр `Main.testSource` задаёт имя класса, который реализует `test.TestList` и возвращает тесты для
запуска:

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

### 3. Тест

Класс теста наследует `test.TestBuilder`. Метаданные теста объявляются аннотациями, а сценарий пишется
в `execute`. Импорты действий и page objects ниже опущены:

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

### 4. Запуск

```shell
./gradlew :<module_name>:run --args="-configuration=configuration.json -threads=2 -tests=LoginAndLogoutTest"
```

## Конфигурация

Файл конфигурации имеет следующие блоки верхнего уровня:

| Блок | Описание |
|------|----------|
| `Main` | Имя запуска, число потоков, драйвер и репортёры, класс списка тестов и уровень консольного лога. Обязательный |
| `WebDriver` | Браузер, URL приложения, адрес сервера Selenium и таймауты. Обязательный для `driver.web.WebDriver` |
| `AppiumDriver` | Таймауты, общие desired capabilities и список устройств. Обязательный для `driver.mobile.*` |
| `ChromeOptions`, `FirefoxOptions`, `EdgeOptions`, `SafariOptions` | Списки аргументов командной строки браузеров |
| `Screenshot` | Формат и качество скриншотов ошибок, настройки сравнения скриншотов и каталоги |
| `PreloaderElements` | Локаторы прелоадеров, которые раннер пережидает при загрузке страницы |
| `DatabaseList` | Базы данных, доступные действию `executeSql` |
| `UserList` | Пользователи, доступные действию `importUser` |
| `AllureReporter`, `CsvReporter`, `DatabaseReporter` | Настройки включённых репортёров |

Полные примеры для веб-тестов, тестов Android и iOS, описание параметров скриншотов и список устаревших
параметров `Screenshot`: [docs/ru/config_example.md](docs/ru/config_example.md).

Репортёры и их настройки: [docs/ru/reporter_usage.md](docs/ru/reporter_usage.md).

## Написание тестов

Тест наследует `test.TestBuilder`; метаданные теста объявляются аннотациями:

```kotlin
@TestCase(id = "TEST_01", name = "My test")
@TestSuite("Section", "Subsection")
@TestTags("smoke")
@Allure(id = "101", description = "The description of the test")
class MyTest : TestBuilder() {
    override fun execute() {
        // сценарий теста
    }
}
```

- `@TestCase(id, name)` — обязательная, идентификатор и имя теста в отчётах; идентификатор должен быть
  уникальным в пределах списка тестов;
- `@TestSuite(levels...)` — путь разделов теста, не больше 10 уровней; репортёр может отобразить уровни на
  иерархию своего отчёта, репортёр Allure читает первые три из них как `epic`, `feature` и `story`, когда
  аннотация `@Allure` оставляет все три пустыми;
- `@TestTags(values...)` — теги теста, пробелы по краям обрезаются, дубликаты удаляются;
- `@Allure(...)` — метаданные отчёта Allure: `id`, `epic`, `feature`, `story`, `description`, `severity`,
  `tmsLink`, `issue` и ссылки;
- `@DisabledTest(reason = "...")` — тест не запускается, причина печатается в списке отключённых тестов.

Метод `execute` теста содержит его части:

- `before { }` — подготовительные шаги, они выполняются перед основными шагами;
- шаги теста — основные шаги, они вызываются прямо в `execute`;
- `after { }` — завершающие шаги, они выполняются после основных шагов;
- `step("<step_id>", <action>)` — шаг с действием, действие — это вызов функции, например
  `click(element)`, `setPage(page)`, `checkLoadPage(page)`;
- `step("<step_id>", <action>, name = "<name>")` — тот же шаг с именем шага вместо имени действия по
  умолчанию;
- `step("<step_id>", "<name>") { }` — составной шаг, остальные шаги вызываются в его теле и образуют
  вложенные шаги этого шага; вложенные шаги шага не выполняются, если обязательный вложенный шаг завершился
  неуспешно;
- `step("<step_id>", <action>, optional = true)` и `step("<step_id>", "<name>", optional = true) { }` —
  опциональный шаг, неуспех опционального шага не останавливает тест.

Шаги разрешены только в `execute`: вызов `step`, `before` или `after` вне его, в том числе из хелпера,
вызванного в `init`, завершается с `IllegalStateException`, в сообщении которой названо
`override fun execute()`.

Идентификаторы шагов образуют путь шага в отчёте, например `TEST_01.01.02`.

Значения, полученные в ходе теста (от `setValueToStorage`, `importUser`, `executeSql`, `getUrlValue`),
хранятся в хранилище теста и могут использоваться в следующих шагах как плейсхолдеры `{alias}`. Подстановка
выполняется в параметрах действий: в значениях, передаваемых в `setFieldValue`, `checkElementValue` и
`setSelectValue`, в тексте SQL у `executeSql`, в скрипте `executeJavaScript`, в параметрах URL у
`setPage` и в аргументах локатора, передаваемых через `locatorArgument(...)`. Плейсхолдер в самой строке
локатора не заменяется.

Список всех доступных действий с поддерживаемыми платформами:
[docs/ru/actions.md](docs/ru/actions.md). Подробное описание отдельных действий с примерами использования:
[docs/ru/actions/](docs/ru/actions/).

Page objects — это классы, наследующие `test.page.Page`; элементы создаются через `test.page.Element` и
`test.element.Locator`:

```kotlin
class LoginPage(pageData: PageData) : Page(pageData) {
    val usernameEdit = Element(Locator("//input[@id='user-name']"), displayName = "Username")
    val passwordEdit = Element(Locator("//input[@id='password']"), displayName = "Password")
    val loginButton = Element(Locator("//input[@id='login-button']"), displayName = "Login")
}
```

## Запуск тестов

Тесты запускаются задачей `run` Gradle модуля с тестами:

```shell
./gradlew :<module_name>:run --args="<arguments>"
```

Доступные аргументы (все они необязательны):

| Аргумент | Описание | Значение по умолчанию |
|----------|----------|-----------------------|
| `-configuration` | Имя файла конфигурации, ресурс в classpath | `configuration.json` |
| `-threads` | Число одновременно выполняемых тестов, переопределяет `Main.threads` | `Main.threads` |
| `-tests` | Разделённые запятыми простые имена классов тестов для запуска | все тесты списка тестов |
| `-tags` | Разделённые запятыми теги, тест выбирается, когда у него есть хотя бы один из них; регистр не учитывается | все тесты |
| `-suite` | Разделённые запятыми пути сьюта, уровни разделяются `/`, тест выбирается, когда его уровни начинаются с пути; регистр учитывается | все тесты |
| `-id` | Разделённые запятыми идентификаторы тестов, тест выбирается при точном совпадении идентификатора | все тесты |

Примечания:

- `-tests` сопоставляется с простыми именами классов тестов (`LoginAndLogoutTest`, а не полное имя
  класса); имена, не совпавшие ни с одним тестом списка тестов, пропускаются, поэтому запуск может начаться
  с меньшим числом тестов или без тестов вообще — проверьте строку `Tests to run` в логе;
- значения одного аргумента объединяются по «ИЛИ», разные аргументы — по «И»: `-tags=smoke -suite=A/B`
  выбирает тесты с тегом `smoke`, чей сьют начинается с `A/B`;
- список обрабатывается в фиксированном порядке: сначала валидируются метаданные всего списка тестов, затем
  аргумент `-tests` выбирает классы, затем фильтры по метаданным выбирают классы, затем отделяются тесты с
  `@DisabledTest`; класс, который запуск не стартует, не создаётся;
- тест с `@DisabledTest` не запускается, в лог печатаются список отключённых тестов с причинами и сводка
  `Tests to run: <X> (total: <T>, filtered out: <Y>, disabled: <Z>)`;
- каждый тест выполняется в отдельном потоке со своей сессией репортёров и своим хранилищем значений, а
  сессия драйвера создаётся через `openBrowser` / `openApp` внутри этого потока, поэтому число потоков
  ограничено числом браузеров или устройств, доступных на серверах Selenium и Appium;
- `Main.threads` должен присутствовать в конфигурации, даже если передан `-threads`.

#### Пример

```shell
./gradlew :example-web-tests:run --args="-configuration=configuration.json -threads=12 -tests=LoginAndLogoutTest,LoginFormValidationTest"
```

## Отчёты

Репортёры включаются параметром `Main.reporterImpl`. Это может быть одно имя репортёра или список имён,
чтобы сохранить отчёт сразу в нескольких форматах:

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

Доступные репортёры:

- `reporter.allure.AllureReporter` — результаты Allure Report, по умолчанию в `build/allure-results`
  модуля; отчёт можно посмотреть командной строкой Allure (`allure serve build/allure-results`);
- `reporter.csv.CsvReporter` — файл с шагами каждого теста, по умолчанию в `build/csv-results`;
- `reporter.database.DatabaseReporter` — запуски, тесты и шаги в базе данных PostgreSQL приложения
  отчётов. Проект должен уже существовать в этой базе, `projectId` (UUID) — обязательный параметр.

Настройки, значения по умолчанию и описание параметров скриншота ошибки:
[docs/ru/reporter_usage.md](docs/ru/reporter_usage.md).

## Скриншоты

Скриншот делает действие `checkLoadPage`, когда внутри шага вызывается `takeScreenshot(...)`, например
`step("02", checkLoadPage(loginPage) { takeScreenshot() })`.
Изображение сравнивается с эталонным изображением того же теста и шага:

- эталонное изображение хранится в `Screenshot.baselineScreenshotDir`, актуальное изображение и
  изображение с различиями — в `Screenshot.actualScreenshotDir`;
- `Screenshot.allowableDifference` задаёт допустимое число различающихся пикселей; при его превышении
  сохраняется изображение с различиями;
- `Screenshot.saveBaselineIfMissing` сохраняет актуальное изображение как новый эталон, когда эталон
  отсутствует;
- шаг с отсутствующим эталоном, с различием выше допустимого или с незаданными каталогами скриншотов
  становится `BROKEN`;
- `Screenshot.takeScreenshotOnError` делает скриншот для неуспешных шагов, его формат и качество задают
  `Screenshot.errorScreenshotFormat` (`JPEG`, `PNG` или `WebP`) и `Screenshot.errorScreenshotQuality`.

Скриншоты сравнения всегда сохраняются как файлы PNG. Параметры `Screenshot` описаны в
[docs/ru/config_example.md](docs/ru/config_example.md).

## Документация

| Документ | Содержание |
|----------|------------|
| [docs/ru/writing_tests.md](docs/ru/writing_tests.md) | Как пишется тест: шаги, page objects, элементы, хранилище теста, статусы, логирование |
| [docs/ru/config_example.md](docs/ru/config_example.md) | Каждый блок и каждый параметр конфигурации со значениями по умолчанию |
| [docs/ru/actions.md](docs/ru/actions.md) | Список всех доступных действий и поддерживаемые платформы |
| [docs/ru/actions/](docs/ru/actions/) | Страница для каждого действия: сигнатура, параметры и примеры использования |
| [docs/ru/screenshots.md](docs/ru/screenshots.md) | Скриншоты и сравнение: эталонное и актуальное изображения, различия, игнорируемые области, длинные скриншоты |
| [docs/ru/reporter_usage.md](docs/ru/reporter_usage.md) | Репортёры Allure, CSV и Database, метаданные Allure, формат скриншота ошибки, сравнение репортёров |
| [docs/ru/troubleshooting.md](docs/ru/troubleshooting.md) | Сообщения раннера и что с ними делать |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Как собирать проект, структура кода, как добавить действие или параметр |

## Примеры

Каталог `example-web-tests` содержит примеры веб-тестов для публичного сайта `saucedemo.com`:

- `pages/` — page objects и списки страниц;
- `tests/` — тесты с составными шагами;
- `users/` — тестовые пользователи, используемые в тестах;
- `TestList.kt` — класс списка тестов;
- `src/main/resources/configuration.json` — файл конфигурации: он ожидает сервер Selenium по адресу
  `http://localhost:4444/wd/hub`, а каталоги скриншотов заданы абсолютными путями машины автора —
  поправьте их перед первым запуском.

У примера есть собственная задача `run`, его можно запустить напрямую:

```shell
./gradlew :example-web-tests:run
```

## Лицензия

Проект распространяется по лицензии Apache License, Version 2.0. Подробности — в файле [LICENSE](LICENSE).
