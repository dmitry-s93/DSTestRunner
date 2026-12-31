[English](../../en/actions/is_exist.md) | **Русский**

# Действие: isExist

Проверяет наличие элемента на странице или экране.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Сигнатура

```kotlin
fun isExist(element: Element, function: (IsExistAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | По умолчанию | Описание |
|----------|--------------|----------|
| `element` | — | Элемент для проверки |
| `scrollToFindElement` | `true` в вебе и Android, `false` в iOS | Ищет элемент прокруткой страницы или экрана |
| `waitAtMostMillis` | `elementTimeout` | Время ожидания элемента; `0` выполняет одну проверку без ожидания |
| `locatorArgument(value: String)` | — | Подставляет значение в плейсхолдер `%s` локатора |

## Пример использования

```kotlin
step("01", isExist(loginPage.loginButton))

// Элемент проверяется один раз, без ожидания
step("02", isExist(loginPage.errorMessage) {
    waitAtMostMillis = 0
})

// Элемент появляется только после прокрутки экрана
step("03", isExist(catalogPage.lastItem) {
    scrollToFindElement = true
    waitAtMostMillis = 5000
})
```

## Примечания

- шаг становится `FAILED`, когда элемент не найден, и проходит, когда он найден;
- элемент ожидается весь `elementTimeout` (или `waitAtMostMillis`), поэтому негативная проверка отсутствующего
  элемента занимает весь таймаут, если не задано `waitAtMostMillis = 0`;
- в вебе элемент, который не отображается, не считается найденным, в Android и iOS элемент считается
  найденным, когда он присутствует в иерархии экрана; `Locator(..., ignoreVisibility = true)` отключает
  проверку видимости веб-драйвера;
- устаревшая перегрузка `isExist(elementName)` принимает имя элемента текущей страницы.
