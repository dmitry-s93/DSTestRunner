**English** | [Русский](../../ru/actions/execute_javascript.md)

# Action: executeJavaScript

Executes a JavaScript script on the current page.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ❌ | ❌ |

## Signature

```kotlin
fun executeJavaScript(function: (ExecuteJavaScriptAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Required | Description |
|-----------|:--------:|-------------|
| `script` | one of two | Text of the script; processed by the test storage placeholders |
| `jsFile` | one of two | Name of a file with the script in the `js/` directory of the resources |
| `jsFileParameter(param: String, value: String)` | ❌ | Substitutes the value into the `{param}` placeholder of the script file |

## Usage example

```kotlin
// A script in the step
step("01", executeJavaScript {
    script = "window.scrollTo(0, document.body.scrollHeight);"
})

// A script in resources/js/ with a parameter
step("02", executeJavaScript {
    jsFile = "set_local_storage.js"
    jsFileParameter("token", "{AuthToken}")
})

// Prepares the state of the page for the following checks
step("03", executeJavaScript {
    script = "localStorage.setItem('agreed', 'true');"
})

// A script with a value of the test storage
step("04", executeJavaScript {
    script = "document.querySelector('#search').value = '{SearchQuery}';"
})
```

## Notes

- the script is executed with `executeJavaScript` of the driver, the value returned by the script is not
  passed to the test: a script is used to change the state of the page, read the state with the element
  actions such as `checkElementValue` or `setValueToStorage`;
- an empty script makes the step `BROKEN` with the message about the empty script;
- the text of `script` is processed by the test storage placeholders, a file with `jsFile` is processed only
  by the values of `jsFileParameter`;
- the action is implemented only by the web driver, the mobile drivers raise `NotImplementedError`.
