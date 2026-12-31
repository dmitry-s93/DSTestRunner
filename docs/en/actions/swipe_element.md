**English** | [Русский](../../ru/actions/swipe_element.md)

# Action: swipeElement

Swipes an element in the specified direction.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ✅ |

## Signature

```kotlin
fun swipeElement(element: Element, direction: Direction, function: (SwipeElementAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Default | Description |
|-----------|---------|-------------|
| `element` | — | The element to swipe |
| `direction` | — | Direction of the swipe: `Direction.UP`, `Direction.DOWN`, `Direction.LEFT` or `Direction.RIGHT` |
| `locatorArgument(value: String)` | — | Substitutes the value into the `%s` placeholder of the locator |

## Usage example

```kotlin
step("01", swipeElement(catalogPage.productList, Direction.UP))
step("02", swipeElement(galleryPage.photo, Direction.LEFT))
```

## Notes

- the swipe starts at the center of the element and ends at the border of the viewport of the device in the
  specified direction, so the whole screen area is used, not the element only;
- the swipe may change the position of the screen and the set of the visible elements;
- the action is implemented only by the mobile drivers, the web driver raises `NotImplementedError`;
- the deprecated overload `swipeElement(elementName, direction)` accepts the name of an element of the
  current page.
