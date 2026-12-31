[English](../../en/actions/is_enabled.md) | **Русский**

# Действие: isEnabled

Проверяет, что элемент включён.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Сигнатура

```kotlin
fun isEnabled(element: Element, function: (IsEnabledAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | По умолчанию | Описание |
|----------|--------------|----------|
| `element` | — | Элемент для проверки |
| `locatorArgument(value: String)` | — | Подставляет значение в плейсхолдер `%s` локатора |

## Пример использования

```kotlin
step("01", setFieldValue(loginPage.usernameEdit, standardUser.login))
step("02", setFieldValue(loginPage.passwordEdit, standardUser.password))
step("03", isEnabled(loginPage.loginButton))
step("04", click(loginPage.loginButton))
```

## Примечания

- шаг становится `FAILED`, когда элемент отключён, и проходит, когда он включён;
- в вебе отключённое состояние — это атрибут `disabled` элемента, на мобильных платформах — свойство
  `enabled` элемента;
- отсутствующий элемент делает шаг `BROKEN` с ошибкой поиска;
- устаревшая перегрузка `isEnabled(elementName)` принимает имя элемента текущей страницы.
