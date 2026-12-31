**English** | [Русский](../../ru/actions/set_field_value.md)

# Action: setFieldValue

Enters a value into an input field, the field is cleared before the value is entered.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ⚠️ the iOS driver ignores `sequenceMode()` |

## Signature

```kotlin
fun setFieldValue(element: Element, value: String, function: (SetFieldValueAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Default | Description |
|-----------|---------|-------------|
| `element` | — | The input field |
| `value` | — | The value to enter; processed by the test storage placeholders |
| `sequenceMode()` | off | Enters the value character by character with a delay of 50 ms |
| `hideKeyboard` | `true` | Hides the keyboard after entering the value on mobile |
| `locatorArgument(value: String)` | — | Substitutes the value into the `%s` placeholder of the locator |

## Usage example

```kotlin
step("01", setFieldValue(loginPage.usernameEdit, standardUser.login))

// The value is taken from the test storage
step("02", setFieldValue(formPage.emailEdit, "{Email}"))

// The field does not accept a value entered at once: enter it character by character
step("03", setFieldValue(formPage.phoneEdit, "+79990000000") {
    sequenceMode()
})

// Keep the keyboard open on mobile, for example before pressing the next button of the keyboard
step("04", setFieldValue(formPage.searchEdit, "query") {
    hideKeyboard = false
})
```

## Notes

- the field is cleared before the value is entered: on web with the `clear()` call on Safari and with the
  select-all and delete keys on the other browsers, on mobile with `clear()`;
- on Android `sequenceMode()` uses the `mobile: type` command of Appium, on web the value is sent character
  by character; the iOS driver enters the whole value regardless of `sequenceMode()`;
- `hideKeyboard` is used only on mobile: Android hides the keyboard when it is shown, iOS presses the
  hide keyboard button;
- the deprecated overload `setFieldValue(elementName, value)` accepts the name of an element of the current
  page.
