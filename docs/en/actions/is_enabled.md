**English** | [Русский](../../ru/actions/is_enabled.md)

# Action: isEnabled

Checks that the element is enabled.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Signature

```kotlin
fun isEnabled(element: Element, function: (IsEnabledAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Default | Description |
|-----------|---------|-------------|
| `element` | — | The element to check |
| `locatorArgument(value: String)` | — | Substitutes the value into the `%s` placeholder of the locator |

## Usage example

```kotlin
step("01", setFieldValue(loginPage.usernameEdit, standardUser.login))
step("02", setFieldValue(loginPage.passwordEdit, standardUser.password))
step("03", isEnabled(loginPage.loginButton))
step("04", click(loginPage.loginButton))
```

## Notes

- the step becomes `FAILED` when the element is disabled and passes when it is enabled;
- on web the disabled state is the `disabled` attribute of the element, on mobile the `enabled` property of
  the element;
- a missing element makes the step `BROKEN` with the search error;
- the deprecated overload `isEnabled(elementName)` accepts the name of an element of the current page.
