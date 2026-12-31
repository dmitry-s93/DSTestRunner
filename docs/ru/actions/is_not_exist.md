[English](../../en/actions/is_not_exist.md) | **Русский**

# Действие: isNotExist

Проверяет отсутствие элемента на странице или экране.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Сигнатура

```kotlin
fun isNotExist(element: Element, function: (IsNotExistAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | По умолчанию | Описание |
|----------|--------------|----------|
| `element` | — | Элемент для проверки |
| `scrollToFindElement` | `true` в вебе и Android, `false` в iOS | Ищет элемент прокруткой страницы или экрана |
| `waitAtMostMillis` | `elementTimeout` | Время ожидания исчезновения элемента; `0` выполняет одну проверку без ожидания |
| `locatorArgument(value: String)` | — | Подставляет значение в плейсхолдер `%s` локатора |

## Пример использования

```kotlin
step("01", isNotExist(loginPage.errorMessage))

// Прелоадер исчезает после загрузки, шаг его ждёт
step("02", isNotExist(mainPage.preloader) {
    waitAtMostMillis = 10000
})

// Однократная проверка отсутствия
step("03", isNotExist(mainPage.cachedBanner) {
    waitAtMostMillis = 0
})
```

## Примечания

- шаг проходит, когда элемент не найден, и становится `FAILED`, когда он найден за отведённое время;
- шаг можно использовать вместо `waitTime`, чтобы дождаться исчезновения прелоадера или баннера;
- устаревшая перегрузка `isNotExist(elementName)` принимает имя элемента текущей страницы.
