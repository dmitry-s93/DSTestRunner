[English](../../en/actions/open_browser.md) | **Русский**

# Действие: openBrowser

Запускает сессию драйвера и открывает браузер на указанной странице.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ❌ | ❌ |

## Сигнатура

```kotlin
fun openBrowser(
    page: Page,
    browserType: BrowserType = WebDriverConfig.browserType,
    function: (OpenBrowserAction.() -> Unit)? = null
): ActionData
```

## Параметры

| Параметр | Обязательный | Описание |
|----------|:------------:|----------|
| `page` | ✅ | Страница для открытия; она становится текущей страницей теста |
| `browserType` | ❌ | Браузер для этой сессии: `BrowserType.CHROME`, `FIREFOX`, `EDGE` или `SAFARI`; по умолчанию значение `WebDriver.browser` конфигурации |
| `function` | ❌ | Блок параметров, у действия нет собственных параметров |

## Пример использования

```kotlin
before {
    step("01_before", openBrowser(loginPage))
    step("02_before", checkLoadPage(loginPage))
}
```

Открытие страницы в другом браузере для одного теста:

```kotlin
step("01_before", openBrowser(loginPage, BrowserType.FIREFOX))
```

## Примечания

- класс драйвера берётся из `Main.driverImpl`, открытая сессия драйвера, обнаруженная до создания новой,
  сначала закрывается;
- URL страницы строится из `WebDriver.url` и `PageData.urlPath`; пустой URL делает шаг `BROKEN` с
  `PageUrlNotSpecified`;
- действие только открывает страницу, оно не ждёт её загрузки: используйте `checkLoadPage` следующим шагом;
- `browserType` переопределяет `WebDriver.browser` только для этого теста, опции командной строки выбранного
  браузера (`ChromeOptions`, `FirefoxOptions`, `EdgeOptions`) применяются;
- страница, переданная действию, становится текущей страницей и определяет элементы, доступные для устаревших
  вызовов по строке.
