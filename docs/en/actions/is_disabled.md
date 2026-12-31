**English** | [Русский](../../ru/actions/is_disabled.md)

# Action: isDisabled

Checks that the element is disabled.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Signature

```kotlin
fun isDisabled(element: Element, function: (IsDisabledAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Default | Description |
|-----------|---------|-------------|
| `element` | — | The element to check |
| `locatorArgument(value: String)` | — | Substitutes the value into the `%s` placeholder of the locator |

## Usage example

```kotlin
step("01", isDisabled(formPage.submitButton))

step("02", setFieldValue(formPage.emailEdit, "{Email}"))
step("03", isEnabled(formPage.submitButton))
```

## Notes

- the step becomes `FAILED` when the element is enabled and passes when it is disabled;
- the action is the opposite of `isEnabled`: both check the same property of the element;
- a missing element makes the step `BROKEN` with the search error;
- the deprecated overload `isDisabled(elementName)` accepts the name of an element of the current page.
