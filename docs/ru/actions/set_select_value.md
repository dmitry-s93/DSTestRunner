[English](../../en/actions/set_select_value.md) | **Русский**

# Действие: setSelectValue

Выбирает значение по видимому тексту из выпадающего списка.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ❌ | ❌ |

## Сигнатура

```kotlin
fun setSelectValue(element: Element, value: String, function: (SetSelectValueAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | По умолчанию | Описание |
|----------|--------------|----------|
| `element` | — | Выпадающий список (`<select>`) |
| `value` | — | Видимый текст варианта для выбора; обрабатывается плейсхолдерами хранилища теста |
| `locatorArgument(value: String)` | — | Подставляет значение в плейсхолдер `%s` локатора |

## Пример использования

```kotlin
step("01", setSelectValue(filterPage.dayOfWeekSelect, "Tuesday"))

// Значение берётся из хранилища теста
step("02", setSelectValue(filterPage.citySelect, "{City}"))
```

## Примечания

- в вебе действие выбирает вариант по видимому тексту (`Select.selectByVisibleText`), текст должен совпадать с
  вариантом точно;
- драйверы Android и iOS действие не реализуют: вызов выбрасывает `NotImplementedError`, который прерывает тест
  и не преобразуется в шаг `BROKEN`. На мобильных платформах открывайте список нажатием `click` и выбирайте
  вариант нажатием `click` на его элемент;
- устаревшая перегрузка `setSelectValue(elementName, value)` принимает имя элемента текущей страницы.
