**English** | [Русский](../../ru/actions/check_input_field.md)

# Action: checkInputField

Checks an input field: the maximum length, the allowed characters and the pattern of the value.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Signature

```kotlin
fun checkInputField(element: Element, function: (CheckInputFieldAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Default | Description |
|-----------|---------|-------------|
| `element` | — | The input field to check |
| `maxSize` | `Element.maxSize` | Maximum length of the value of the field |
| `allowedChars` | `Element.allowedChars` | Characters allowed in the field, a regular expression character class body |
| `pattern` | `Element.pattern` | Regular expression that the value of the field must match |
| `doNotCheckAllowedChars()` | off | Skips the check of the allowed characters |
| `locatorArgument(value: String)` | — | Substitutes the value into the `%s` placeholder of the locator |

## Usage example

```kotlin
// The parameters are set on the element
val phoneEdit = Element(
    Locator("//input[@id='phone']"),
    displayName = "Phone",
    maxSize = 18,
    allowedChars = "0-9+()-",
    pattern = "\\+7\\(\\d{3}\\)-\\d{3}-\\d{2}-\\d{2}"
)

step("01", checkInputField(formPage.phoneEdit))

// The parameters are set in the step
step("02", checkInputField(formPage.codeEdit) {
    maxSize = 6
    allowedChars = "0-9"
    pattern = "\\d{6}"
})

// Only the length and the pattern are checked
step("03", checkInputField(formPage.noteEdit) {
    maxSize = 255
    doNotCheckAllowedChars()
})
```

## Notes

- the action generates values with a regular expression generator and enters them into the field, so it
  changes the current value of the field: call it before the other checks of the same field;
- the checks are: the field cuts a value of twice the maximum length to `maxSize`, the field accepts all the
  allowed characters and rejects other characters, the value matches `pattern`;
- all the failed checks of one call are joined into one message of the step;
- when `allowedChars` is not set, the field is checked with any characters (the pattern `.` is used) and the
  check of the allowed characters only enters random characters;
- the parameters of the action override the parameters of the `Element`, a parameter that is set in both
  places is taken from the action;
- the deprecated overload `checkInputField(elementName)` accepts the name of an element of the current page.
