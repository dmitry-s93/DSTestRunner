[English](../../en/actions/perform_touch_action.md) | **Русский**

# Действие: performTouchAction

Выполняет последовательность сенсорных действий над элементом.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Сигнатура

```kotlin
fun performTouchAction(element: Element, function: (PerformTouchAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | По умолчанию | Описание |
|----------|--------------|----------|
| `element` | — | Элемент, над которым выполняется последовательность; координаты последовательности задаются относительно его центра |
| `pointer()` | — | Возвращает построитель последовательности: `pause(millis)`, `down()`, `up()`, `move(x, y, millis)`, `click(x, y)`, `clickAndMove(startX, startY, endX, endY, millis)`, `longPress(x, y, millis)` |
| `addAction(sequence)` | — | Добавляет последовательность, построенную через `pointer()`, в действие |
| `locatorArgument(value: String)` | — | Подставляет значение в плейсхолдер `%s` локатора |

## Пример использования

```kotlin
// Долгое нажатие в центре элемента
step("01", performTouchAction(mapPage.marker) {
    addAction(
        pointer().longPress(0, 0, 1500)
    )
})

// Перетаскивание из центра элемента вправо
step("02", performTouchAction(sliderPage.knob) {
    addAction(
        pointer().clickAndMove(0, 0, 200, 0, 1000)
    )
})

// Два жеста в одном шаге
step("03", performTouchAction(mapPage.marker) {
    addAction(pointer().click(0, 0))
    addAction(pointer().longPress(0, 0, 700))
})
```

## Примечания

- координаты последовательности задаются относительно центра элемента: `move(100, 0)` перемещает указатель на
  100 пикселей правее центра;
- в iOS координаты делятся на масштаб экрана устройства, поэтому одна и та же последовательность даёт один и
  тот же жест на экране с другой плотностью;
- когда длительность перемещения не задана, в Android и iOS она вычисляется по расстоянию, а в вебе первое
  перемещение выполняется без задержки, а следующие используют 500 мс;
- последовательности одного шага выполняются одна за другой, в iOS — с паузой 250 мс между ними;
- устаревшая перегрузка `performTouchAction(elementName)` принимает имя элемента текущей страницы.
