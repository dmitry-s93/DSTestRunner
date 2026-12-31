[English](../../en/actions/set_value_to_storage.md) | **Русский**

# Действие: setValueToStorage

Сохраняет значение или значение элемента в хранилище теста.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Сигнатура

```kotlin
fun setValueToStorage(
    name: String,
    value: String? = null,
    elementName: String? = null,
    attributeName: String? = null,
    function: (SetValueToStorageAction.() -> Unit)? = null
): ActionData

fun setValueToStorage(
    name: String,
    element: Element,
    attributeName: String? = null,
    function: (SetValueToStorageAction.() -> Unit)? = null
): ActionData
```

## Параметры

| Параметр | Обязательный | Описание |
|----------|:------------:|----------|
| `name` | ✅ | Имя переменной хранилища теста |
| `value` | одно из двух | Значение для сохранения; обрабатывается плейсхолдерами хранилища теста |
| `element` | одно из двух | Элемент, значение которого сохраняется |
| `attributeName` | ❌ | Имя атрибута элемента, значение которого сохраняется вместо текста элемента |
| `locatorArgument(value: String)` | ❌ | Подставляет значение в плейсхолдер `%s` локатора элемента |

## Пример использования

```kotlin
// Сохраняет значение
step("01", setValueToStorage("UserName", "Alex"))

// Сохраняет текст элемента
step("02", setValueToStorage("OrderNumber", orderPage.orderNumberLabel))

// Сохраняет значение атрибута элемента
step("03", setValueToStorage("OrderId", orderPage.orderRow, "data-order-id"))

// Сохраняет значение, содержащее другую переменную
step("04", setValueToStorage("FullName", "{UserName} Petrov"))

// Использует сохранённые переменные в следующих шагах
step("05", setFieldValue(searchPage.searchEdit, "{OrderNumber}"))
```

## Примечания

- значение сохраняется в хранилище теста текущего теста и доступно в следующих шагах как `{name}`;
- вызов без значения и без элемента делает шаг `BROKEN` с сообщением об отсутствующем параметре, пустое имя
  тоже делает шаг `BROKEN`;
- значение элемента — это его текст; в вебе атрибут `value` используется, когда текст пуст, поэтому поле ввода
  сохраняется по его значению; с `attributeName` сохраняется значение указанного атрибута;
- вариант с `elementName` принимает имя элемента текущей страницы; в отличие от остальных перегрузок по строке
  он не устарел, но вариант с объектом `Element` всё равно рекомендуется.
