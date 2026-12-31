**English** | [Русский](../../ru/actions/check_element_value.md)

# Action: checkElementValue

Checks that the value of an element matches the expected value.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Signature

```kotlin
fun checkElementValue(
    element: Element,
    expectedValue: String,
    function: (CheckElementValueAction.() -> Unit)? = null
): ActionData
```

## Parameters

| Parameter | Default | Description |
|-----------|---------|-------------|
| `element` | — | The element to check |
| `expectedValue` | — | The expected value; processed by the test storage placeholders |
| `scrollToFindElement` | `true` | Searches the element by scrolling the page or the screen |
| `waitForExpectedValue()` | off | Waits up to `elementTimeout` for the value to become the expected value |
| `regexMode()` | off | Compares the value with the expected value as a regular expression |
| `locatorArgument(value: String)` | — | Substitutes the value into the `%s` placeholder of the locator |

## Usage example

```kotlin
step("01", checkElementValue(loginPage.errorMessage, "Invalid credentials"))

// The text of the element appears after a request, the step waits for it
step("02", checkElementValue(profilePage.statusLabel, "Active") {
    waitForExpectedValue()
})

// The text contains a changing part, a regular expression is used
step("03", checkElementValue(profilePage.ordersCounter, "\\d+ orders") {
    waitForExpectedValue()
    regexMode()
})

// The expected value is taken from the test storage
step("04", checkElementValue(profilePage.nameLabel, "{UserName}"))
```

## Notes

- the value of an element is its text; on web the text is used and, when the text is empty, the `value`
  attribute of the element is used instead, so an input field is checked by its value;
- the comparison is exact by default: `regexMode()` compares the whole value with the regular expression,
  without `waitForExpectedValue()` the value is read once;
- the step becomes `FAILED` when the value does not match and `BROKEN` when the element is not found;
- the deprecated overload `checkElementValue(elementName, expectedValue)` accepts the name of an element of
  the current page.
