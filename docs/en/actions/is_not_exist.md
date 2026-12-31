**English** | [Русский](../../ru/actions/is_not_exist.md)

# Action: isNotExist

Checks for the absence of an element on the page or the screen.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Signature

```kotlin
fun isNotExist(element: Element, function: (IsNotExistAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Default | Description |
|-----------|---------|-------------|
| `element` | — | The element to check |
| `scrollToFindElement` | `true` on web and Android, `false` on iOS | Searches the element by scrolling the page or the screen |
| `waitAtMostMillis` | `elementTimeout` | Time to wait for the element to disappear; `0` performs a single check without waiting |
| `locatorArgument(value: String)` | — | Substitutes the value into the `%s` placeholder of the locator |

## Usage example

```kotlin
step("01", isNotExist(loginPage.errorMessage))

// The preloader disappears after loading, the step waits for it
step("02", isNotExist(mainPage.preloader) {
    waitAtMostMillis = 10000
})

// A single check of the absence
step("03", isNotExist(mainPage.cachedBanner) {
    waitAtMostMillis = 0
})
```

## Notes

- the step passes when the element is not found and becomes `FAILED` when it is found within the timeout;
- the step can be used instead of `waitTime` to wait for a preloader or a banner to disappear;
- the deprecated overload `isNotExist(elementName)` accepts the name of an element of the current page.
