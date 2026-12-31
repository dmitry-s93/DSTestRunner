**English** | [Русский](../../ru/actions/set_select_value.md)

# Action: setSelectValue

Selects the value with the visible text from the dropdown list.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ❌ | ❌ |

## Signature

```kotlin
fun setSelectValue(element: Element, value: String, function: (SetSelectValueAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Default | Description |
|-----------|---------|-------------|
| `element` | — | The dropdown list (`<select>`) |
| `value` | — | Visible text of the option to select; processed by the test storage placeholders |
| `locatorArgument(value: String)` | — | Substitutes the value into the `%s` placeholder of the locator |

## Usage example

```kotlin
step("01", setSelectValue(filterPage.dayOfWeekSelect, "Tuesday"))

// The value is taken from the test storage
step("02", setSelectValue(filterPage.citySelect, "{City}"))
```

## Notes

- on web the action selects the option with the visible text (`Select.selectByVisibleText`), the text must
  match the option exactly;
- the Android and iOS drivers do not implement the action: the call raises `NotImplementedError`, which
  aborts the test and is not converted to a `BROKEN` step. On mobile open the list with `click` and select
  the option with `click` on its element;
- the deprecated overload `setSelectValue(elementName, value)` accepts the name of an element of the current
  page.
