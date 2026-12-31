[English](../../en/actions/hover_over_element.md) | **Русский**

# Действие: hoverOverElement

Наводит курсор на элемент.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ❌ | ❌ |

## Сигнатура

```kotlin
fun hoverOverElement(element: Element, function: (HoverOverElementAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | По умолчанию | Описание |
|----------|--------------|----------|
| `element` | — | Элемент, на который нужно навести курсор |
| `locatorArgument(value: String)` | — | Подставляет значение в плейсхолдер `%s` локатора |

## Пример использования

```kotlin
step("01", hoverOverElement(menuPage.productsMenu))
step("02", isExist(menuPage.subMenu))

// Элемент с параметризованным локатором
step("03", hoverOverElement(tablePage.rowByName) {
    locatorArgument("Alex")
})
```

## Примечания

- действие реализовано только веб-драйвером, мобильные драйверы выбрасывают `NotImplementedError`;
- курсор остаётся над элементом после действия, поэтому следующий шаг видит состояние наведения, например
  выпадающее меню, которое открывается при наведении;
- курсор переводится в левый верхний угол следующим вызовом `click` веб-драйвера, поэтому состояние наведения
  сохраняется до этого момента.
