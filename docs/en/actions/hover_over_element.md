**English** | [Русский](../../ru/actions/hover_over_element.md)

# Action: hoverOverElement

Moves the cursor over an element.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ❌ | ❌ |

## Signature

```kotlin
fun hoverOverElement(element: Element, function: (HoverOverElementAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Default | Description |
|-----------|---------|-------------|
| `element` | — | The element to move the cursor over |
| `locatorArgument(value: String)` | — | Substitutes the value into the `%s` placeholder of the locator |

## Usage example

```kotlin
step("01", hoverOverElement(menuPage.productsMenu))
step("02", isExist(menuPage.subMenu))

// An element with a parameterized locator
step("03", hoverOverElement(tablePage.rowByName) {
    locatorArgument("Alex")
})
```

## Notes

- the action is implemented only by the web driver, the mobile drivers raise `NotImplementedError`;
- the cursor stays over the element after the action, so the next step sees the hovered state, for example
  a dropdown menu that is opened on hover;
- the cursor is moved to the top left corner by the next `click` of the web driver, so the hovered state is
  kept until then.
