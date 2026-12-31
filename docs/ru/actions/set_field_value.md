[English](../../en/actions/set_field_value.md) | **Русский**

# Действие: setFieldValue

Вводит значение в поле ввода, поле очищается перед вводом значения.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ⚠️ драйвер iOS игнорирует `sequenceMode()` |

## Сигнатура

```kotlin
fun setFieldValue(element: Element, value: String, function: (SetFieldValueAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | По умолчанию | Описание |
|----------|--------------|----------|
| `element` | — | Поле ввода |
| `value` | — | Значение для ввода; обрабатывается плейсхолдерами хранилища теста |
| `sequenceMode()` | выкл. | Вводит значение посимвольно с задержкой 50 мс |
| `hideKeyboard` | `true` | Скрывает клавиатуру после ввода значения на мобильных устройствах |
| `locatorArgument(value: String)` | — | Подставляет значение в плейсхолдер `%s` локатора |

## Пример использования

```kotlin
step("01", setFieldValue(loginPage.usernameEdit, standardUser.login))

// Значение берётся из хранилища теста
step("02", setFieldValue(formPage.emailEdit, "{Email}"))

// Поле не принимает значение, введённое сразу: вводите его посимвольно
step("03", setFieldValue(formPage.phoneEdit, "+79990000000") {
    sequenceMode()
})

// Оставить клавиатуру открытой на мобильном устройстве, например перед нажатием следующей кнопки клавиатуры
step("04", setFieldValue(formPage.searchEdit, "query") {
    hideKeyboard = false
})
```

## Примечания

- поле очищается перед вводом значения: в вебе — вызовом `clear()` в Safari и клавишами выделения всего и
  удаления в остальных браузерах, на мобильных платформах — вызовом `clear()`;
- в Android `sequenceMode()` использует команду Appium `mobile: type`, в вебе значение отправляется посимвольно;
  драйвер iOS вводит значение целиком независимо от `sequenceMode()`;
- `hideKeyboard` используется только на мобильных платформах: Android скрывает клавиатуру, когда она показана,
  iOS нажимает кнопку скрытия клавиатуры;
- устаревшая перегрузка `setFieldValue(elementName, value)` принимает имя элемента текущей страницы.
