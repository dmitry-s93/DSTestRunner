**English** | [Русский](../../ru/actions/get_url_value.md)

# Action: getUrlValue

Gets the current URL of the browser and saves it to the test storage.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ❌ | ❌ |

## Signature

```kotlin
fun getUrlValue(alias: String, function: (GetUrlValueAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Default | Description |
|-----------|---------|-------------|
| `alias` | — | Name of the variable of the test storage for the value |
| `pattern` | — | Regular expression applied to the URL; when the expression has a group, the first group is saved, otherwise the whole match |

## Usage example

```kotlin
// Saves the whole URL
step("01", getUrlValue("CurrentUrl"))

// Saves the identifier of the order from the URL "https://example.com/order/12345"
step("02", getUrlValue("OrderId") {
    pattern = "/order/(\\d+)"
})

// Uses the saved value in the next steps
step("03", setPage(orderPage) {
    setUrlArgument("orderId", "{OrderId}")
})
```

## Notes

- the value is saved to the test storage of the current test and is available in the following steps as
  `{alias}`;
- a URL that does not match the pattern makes the step `BROKEN` with the message about the missing match;
- the action is available only on web: the mobile drivers do not return the current URL.
