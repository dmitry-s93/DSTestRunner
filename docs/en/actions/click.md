**English** | [Русский](../../ru/actions/click.md)

# Action: click

Clicks on an element.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Signature

```kotlin
fun click(element: Element, function: (ClickAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Default | Description |
|-----------|---------|-------------|
| `element` | — | The element to click |
| `scrollToFindElement` | `true` | Searches the element by scrolling the page or the screen |
| `locatorArgument(value: String)` | — | Substitutes the value into the `%s` placeholder of the locator |

## Usage example

```kotlin
step("01", click(loginPage.loginButton))

// An element with a parameterized locator
step("02", click(productsPage.productItem) {
    locatorArgument("{ProductName}")
})

// Do not scroll the page to the element
step("03", click(menuPage.closeButton) {
    scrollToFindElement = false
})
```

## Notes

- the element is searched up to `elementTimeout` (web: `WebDriver.elementTimeout`, mobile:
  `AppiumDriver.elementTimeout`); a missing element makes the step `BROKEN` with the search error;
- when the element becomes stale (`StaleElementReferenceException`), the search is repeated up to three
  times;
- on web the cursor is moved to the top left corner after the click, so the tooltip of the element does not
  stay on the page and does not get into a screenshot;
- the deprecated overload `click(elementName)` accepts the name of an element of the current page.
