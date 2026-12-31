[English](../../en/actions/check_load_page.md) | **Русский**

# Действие: checkLoadPage

Проверяет, что указанная страница загрузилась и, когда это запрошено, делает скриншот страницы.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Сигнатура

```kotlin
fun checkLoadPage(page: Page, function: (CheckLoadPageAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | По умолчанию | Описание |
|----------|--------------|----------|
| `page` | — | Страница для проверки; она становится текущей страницей теста |
| `takeScreenshot(takeScreenshot: Boolean = true, function: (TakeScreenshot.() -> Unit)? = null)` | скриншот не делается | Делает скриншот страницы и сравнивает его с эталонным изображением |
| `skipPreloaderCheck()` | выкл. | Игнорирует элементы блока `PreloaderElements` для этого шага |
| `longScreenshot` (внутри `takeScreenshot`) | `true` | Делает скриншот всей страницы вместо видимой области |
| `elementScreenshot(element, vararg locatorArguments)` (внутри `takeScreenshot`) | — | Делает скриншот только указанного элемента |
| `ignoreElement(element, vararg locatorArguments)` (внутри `takeScreenshot`) | — | Игнорирует элемент при сравнении |
| `ignoreElement(rectangle: Rectangle)` (внутри `takeScreenshot`) | — | Игнорирует область при сравнении |

## Пример использования

```kotlin
// Проверка, что страница загрузилась
step("01", checkLoadPage(loginPage))

// Проверка страницы и снятие скриншота
step("02", checkLoadPage(mainPage) {
    takeScreenshot()
})

// Проверка страницы, прелоадер и динамический блок на скриншоте игнорируются
step("03", checkLoadPage(mainPage) {
    skipPreloaderCheck()
    takeScreenshot {
        ignoreElement(mainPage.userNameLabel)
        ignoreElement(Rectangle(0, 0, 1280, 60))
    }
})

// Скриншот одного элемента и переименование шага
step("04", checkLoadPage(mainPage) {
    takeScreenshot {
        longScreenshot = false
        elementScreenshot(mainPage.sidebar)
    }
}, name = "Main page with the sidebar")
```

## Примечания

- страница проверяется до `WebDriver.pageLoadTimeout` (веб) или `AppiumDriver.pageLoadTimeout` (мобильные):
  идентификатор страницы должен быть найден, а элементы блока `PreloaderElements` не должны отображаться; в
  вебе текущий URL также должен начинаться с URL страницы;
- шаг становится `FAILED`, когда страница не загрузилась вовремя или когда URL не совпадает с URL страницы, и
  `BROKEN`, когда URL страницы построить нельзя;
- скриншот сравнивается с эталонным изображением того же теста и шага, настройки сравнения берутся из блока
  `Screenshot` конфигурации;
- элементы данных страницы добавляются к игнорируемым областям и к области скриншота: `PageData.ignoredElements`,
  `PageData.ignoredRectangles` и `PageData.workArea`; `workArea` используется как область скриншота, когда ни
  страница, ни `takeScreenshot` не задают элемент;
- `PageData.waitTimeBeforeScreenshot` делает паузу перед скриншотом, пауза складывается с
  `Screenshot.waitTimeBeforeScreenshot` конфигурации;
- в мобильных драйверах URL страницы не проверяется. Страница с `urlPath`, проверка загрузки которой падает,
  выбрасывает `NotImplementedError` на мобильных платформах, потому что текущий URL там прочитать нельзя;
  оставляйте `urlPath` незаданным в `PageData` мобильных страниц.
