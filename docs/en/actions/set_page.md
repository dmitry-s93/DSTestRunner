**English** | [Русский](../../ru/actions/set_page.md)

# Action: setPage

Goes to the specified page and makes it the current page.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ❌ | ❌ |

## Signature

```kotlin
fun setPage(page: Page, function: (SetPageAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Default | Description |
|-----------|---------|-------------|
| `page` | — | The page to open; it becomes the current page of the test |
| `pageUrl` | the URL of the page | URL to open instead of the URL built from the page data |
| `addUrlParameter(param: String, value: String)` | — | Adds a query parameter to the URL |
| `setUrlArgument(arg: String, value: String)` | — | Substitutes the value into the `{arg}` placeholder of the URL of the page |

## Usage example

```kotlin
// Goes to the page
step("01", setPage(loginPage))

// Goes to the page with query parameters
step("02", setPage(productsPage) {
    addUrlParameter("sort", "price")
    addUrlParameter("page", "2")
})

// The page has the url path "product/{productId}" and is opened as "product/123"
step("03", setPage(productPage) {
    setUrlArgument("productId", "123")
})

// The value of the argument is taken from the test storage
step("04", setPage(productPage) {
    setUrlArgument("productId", "{ProductId}")
})
```

## Notes

- the URL is built from `WebDriver.url` and `PageData.urlPath`, an empty URL makes the step `BROKEN` with
  `PageUrlNotSpecified`;
- an unreplaced `{argument}` placeholder cuts the URL at the placeholder, so pass a value for every argument
  the page has;
- values of `addUrlParameter` and `setUrlArgument` are processed by the test storage placeholders;
- the action only opens the URL, it does not wait for the page to load: use `checkLoadPage` as the next step.
