[English](../../en/actions/is_disabled.md) | **Русский**

# Действие: isDisabled

Проверяет, что элемент отключён.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Сигнатура

```kotlin
fun isDisabled(element: Element, function: (IsDisabledAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | По умолчанию | Описание |
|----------|--------------|----------|
| `element` | — | Элемент для проверки |
| `locatorArgument(value: String)` | — | Подставляет значение в плейсхолдер `%s` локатора |

## Пример использования

```kotlin
step("01", isDisabled(formPage.submitButton))

step("02", setFieldValue(formPage.emailEdit, "{Email}"))
step("03", isEnabled(formPage.submitButton))
```

## Примечания

- шаг становится `FAILED`, когда элемент включён, и проходит, когда он отключён;
- действие противоположно `isEnabled`: оба проверяют одно и то же свойство элемента;
- отсутствующий элемент делает шаг `BROKEN` с ошибкой поиска;
- устаревшая перегрузка `isDisabled(elementName)` принимает имя элемента текущей страницы.
