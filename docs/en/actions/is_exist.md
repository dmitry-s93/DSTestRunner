**English** | [Русский](../../ru/actions/is_exist.md)

# Action: isExist

Checks for the presence of an element on the page or the screen.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Signature

```kotlin
fun isExist(element: Element, function: (IsExistAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Default | Description |
|-----------|---------|-------------|
| `element` | — | The element to check |
| `scrollToFindElement` | `true` on web and Android, `false` on iOS | Searches the element by scrolling the page or the screen |
| `waitAtMostMillis` | `elementTimeout` | Time to wait for the element; `0` performs a single check without waiting |
| `locatorArgument(value: String)` | — | Substitutes the value into the `%s` placeholder of the locator |

## Usage example

```kotlin
step("01", isExist(loginPage.loginButton))

// The element is checked once, without waiting for it
step("02", isExist(loginPage.errorMessage) {
    waitAtMostMillis = 0
})

// The element appears only after the screen is scrolled
step("03", isExist(catalogPage.lastItem) {
    scrollToFindElement = true
    waitAtMostMillis = 5000
})
```

## Notes

- the step becomes `FAILED` when the element is not found, and passes when it is found;
- the element is waited for the whole `elementTimeout` (or `waitAtMostMillis`), so a negative check of an
  absent element takes the whole timeout unless `waitAtMostMillis = 0` is set;
- on web an element that is not displayed is not considered found, on Android and iOS the element is
  found when it is present in the hierarchy of the screen; `Locator(..., ignoreVisibility = true)` turns
  off the visibility check of the web driver;
- the deprecated overload `isExist(elementName)` accepts the name of an element of the current page.
