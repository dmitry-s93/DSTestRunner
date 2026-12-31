**English** | [Русский](../../ru/actions/perform_touch_action.md)

# Action: performTouchAction

Performs a sequence of touch actions on an element.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Signature

```kotlin
fun performTouchAction(element: Element, function: (PerformTouchAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Default | Description |
|-----------|---------|-------------|
| `element` | — | The element the sequence is performed on; the coordinates of the sequence are relative to its center |
| `pointer()` | — | Returns a builder of the sequence: `pause(millis)`, `down()`, `up()`, `move(x, y, millis)`, `click(x, y)`, `clickAndMove(startX, startY, endX, endY, millis)`, `longPress(x, y, millis)` |
| `addAction(sequence)` | — | Adds the sequence built by `pointer()` to the action |
| `locatorArgument(value: String)` | — | Substitutes the value into the `%s` placeholder of the locator |

## Usage example

```kotlin
// A long press in the center of the element
step("01", performTouchAction(mapPage.marker) {
    addAction(
        pointer().longPress(0, 0, 1500)
    )
})

// A drag from the center of the element to the right
step("02", performTouchAction(sliderPage.knob) {
    addAction(
        pointer().clickAndMove(0, 0, 200, 0, 1000)
    )
})

// Two gestures in one step
step("03", performTouchAction(mapPage.marker) {
    addAction(pointer().click(0, 0))
    addAction(pointer().longPress(0, 0, 700))
})
```

## Notes

- the coordinates of the sequence are relative to the center of the element: `move(100, 0)` moves the
  pointer 100 pixels to the right of the center;
- on iOS the coordinates are divided by the screen scale of the device, so the same sequence gives the same
  gesture on a screen with another density;
- when the duration of a move is not set, on Android and iOS it is calculated from the distance, on web the
  first move has no delay and the following ones use 500 ms;
- the sequences of one step are performed one after another, on iOS with a pause of 250 ms between them;
- the deprecated overload `performTouchAction(elementName)` accepts the name of an element of the current
  page.
