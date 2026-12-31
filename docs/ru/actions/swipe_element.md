[English](../../en/actions/swipe_element.md) | **Русский**

# Действие: swipeElement

Делает свайп по элементу в указанном направлении.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ✅ |

## Сигнатура

```kotlin
fun swipeElement(element: Element, direction: Direction, function: (SwipeElementAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | По умолчанию | Описание |
|----------|--------------|----------|
| `element` | — | Элемент, по которому делается свайп |
| `direction` | — | Направление свайпа: `Direction.UP`, `Direction.DOWN`, `Direction.LEFT` или `Direction.RIGHT` |
| `locatorArgument(value: String)` | — | Подставляет значение в плейсхолдер `%s` локатора |

## Пример использования

```kotlin
step("01", swipeElement(catalogPage.productList, Direction.UP))
step("02", swipeElement(galleryPage.photo, Direction.LEFT))
```

## Примечания

- свайп начинается в центре элемента и заканчивается на границе области просмотра устройства в указанном
  направлении, поэтому используется вся область экрана, а не только элемент;
- свайп может изменить положение экрана и набор видимых элементов;
- действие реализовано только мобильными драйверами, веб-драйвер выбрасывает `NotImplementedError`;
- устаревшая перегрузка `swipeElement(elementName, direction)` принимает имя элемента текущей страницы.
