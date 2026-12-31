[English](../../en/actions/click.md) | **Русский**

# Действие: click

Нажимает на элемент.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Сигнатура

```kotlin
fun click(element: Element, function: (ClickAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | По умолчанию | Описание |
|----------|--------------|----------|
| `element` | — | Элемент, на который нужно нажать |
| `scrollToFindElement` | `true` | Ищет элемент прокруткой страницы или экрана |
| `locatorArgument(value: String)` | — | Подставляет значение в плейсхолдер `%s` локатора |

## Пример использования

```kotlin
step("01", click(loginPage.loginButton))

// Элемент с параметризованным локатором
step("02", click(productsPage.productItem) {
    locatorArgument("{ProductName}")
})

// Не прокручивать страницу к элементу
step("03", click(menuPage.closeButton) {
    scrollToFindElement = false
})
```

## Примечания

- элемент ищется до `elementTimeout` (веб: `WebDriver.elementTimeout`, мобильные: `AppiumDriver.elementTimeout`);
  отсутствующий элемент делает шаг `BROKEN` с ошибкой поиска;
- когда элемент становится устаревшим (`StaleElementReferenceException`), поиск повторяется до трёх раз;
- в вебе курсор после нажатия переводится в левый верхний угол, чтобы всплывающая подсказка элемента не
  оставалась на странице и не попадала на скриншот;
- устаревшая перегрузка `click(elementName)` принимает имя элемента текущей страницы.
