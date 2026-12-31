[English](../../en/actions/set_page.md) | **Русский**

# Действие: setPage

Переходит на указанную страницу и делает её текущей страницей.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ❌ | ❌ |

## Сигнатура

```kotlin
fun setPage(page: Page, function: (SetPageAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | По умолчанию | Описание |
|----------|--------------|----------|
| `page` | — | Страница для открытия; она становится текущей страницей теста |
| `pageUrl` | URL страницы | URL для открытия вместо URL, построенного из данных страницы |
| `addUrlParameter(param: String, value: String)` | — | Добавляет параметр запроса к URL |
| `setUrlArgument(arg: String, value: String)` | — | Подставляет значение в плейсхолдер `{arg}` URL страницы |

## Пример использования

```kotlin
// Переход на страницу
step("01", setPage(loginPage))

// Переход на страницу с параметрами запроса
step("02", setPage(productsPage) {
    addUrlParameter("sort", "price")
    addUrlParameter("page", "2")
})

// Страница имеет путь "product/{productId}" и открывается как "product/123"
step("03", setPage(productPage) {
    setUrlArgument("productId", "123")
})

// Значение аргумента берётся из хранилища теста
step("04", setPage(productPage) {
    setUrlArgument("productId", "{ProductId}")
})
```

## Примечания

- URL строится из `WebDriver.url` и `PageData.urlPath`, пустой URL делает шаг `BROKEN` с `PageUrlNotSpecified`;
- незаменённый плейсхолдер `{argument}` обрезает URL на этом плейсхолдере, поэтому передавайте значение для
  каждого аргумента страницы;
- значения `addUrlParameter` и `setUrlArgument` обрабатываются плейсхолдерами хранилища теста;
- действие только открывает URL, оно не ждёт загрузки страницы: используйте `checkLoadPage` следующим шагом.
