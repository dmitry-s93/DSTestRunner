**English** | [Русский](../../ru/actions/upload_file.md)

# Action: uploadFile

Uploads a file to the file upload field.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ❌ | ❌ |

## Signature

```kotlin
fun uploadFile(element: Element, filePath: String, function: (UploadFileAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Default | Description |
|-----------|---------|-------------|
| `element` | — | The file upload field (`<input type="file">`) |
| `filePath` | — | Path to the file on the machine of the test runner; processed by the test storage placeholders |
| `locatorArgument(value: String)` | — | Substitutes the value into the `%s` placeholder of the locator |

## Usage example

```kotlin
step("01", uploadFile(formPage.uploadInput, "/home/user/images/flower.png"))

// The path is taken from the test storage
step("02", uploadFile(formPage.uploadInput, "{ImagePath}"))
```

## Notes

- the file must exist on the machine where the tests run: the path is sent to the browser through the
  WebDriver, so it is a path of the machine of the Selenium server;
- the field is searched even when it is hidden, the visibility of the element is not checked;
- the name of the step contains the name of the file, not the whole path;
- the deprecated overload `uploadFile(elementName, filePath)` accepts the name of an element of the current
  page.
