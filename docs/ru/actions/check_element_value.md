[English](../../en/actions/check_element_value.md) | **Русский**

# Действие: checkElementValue

Проверяет, что значение элемента совпадает с ожидаемым значением.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Сигнатура

```kotlin
fun checkElementValue(
    element: Element,
    expectedValue: String,
    function: (CheckElementValueAction.() -> Unit)? = null
): ActionData
```

## Параметры

| Параметр | По умолчанию | Описание |
|----------|--------------|----------|
| `element` | — | Элемент для проверки |
| `expectedValue` | — | Ожидаемое значение; обрабатывается плейсхолдерами хранилища теста |
| `scrollToFindElement` | `true` | Ищет элемент прокруткой страницы или экрана |
| `waitForExpectedValue()` | выкл. | Ждёт до `elementTimeout`, пока значение не станет ожидаемым |
| `regexMode()` | выкл. | Сравнивает значение с ожидаемым как регулярное выражение |
| `locatorArgument(value: String)` | — | Подставляет значение в плейсхолдер `%s` локатора |

## Пример использования

```kotlin
step("01", checkElementValue(loginPage.errorMessage, "Invalid credentials"))

// Текст элемента появляется после запроса, шаг его ждёт
step("02", checkElementValue(profilePage.statusLabel, "Active") {
    waitForExpectedValue()
})

// Текст содержит изменяющуюся часть, используется регулярное выражение
step("03", checkElementValue(profilePage.ordersCounter, "\\d+ orders") {
    waitForExpectedValue()
    regexMode()
})

// Ожидаемое значение берётся из хранилища теста
step("04", checkElementValue(profilePage.nameLabel, "{UserName}"))
```

## Примечания

- значение элемента — это его текст; в вебе используется текст, а когда текст пуст, вместо него используется
  атрибут `value` элемента, поэтому поле ввода проверяется по его значению;
- сравнение по умолчанию точное: `regexMode()` сравнивает всё значение с регулярным выражением, без
  `waitForExpectedValue()` значение читается один раз;
- шаг становится `FAILED`, когда значение не совпадает, и `BROKEN`, когда элемент не найден;
- устаревшая перегрузка `checkElementValue(elementName, expectedValue)` принимает имя элемента текущей
  страницы.
