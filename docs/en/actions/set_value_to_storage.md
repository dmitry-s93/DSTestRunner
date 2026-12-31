**English** | [Русский](../../ru/actions/set_value_to_storage.md)

# Action: setValueToStorage

Saves a value or the value of an element to the test storage.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Signature

```kotlin
fun setValueToStorage(
    name: String,
    value: String? = null,
    elementName: String? = null,
    attributeName: String? = null,
    function: (SetValueToStorageAction.() -> Unit)? = null
): ActionData

fun setValueToStorage(
    name: String,
    element: Element,
    attributeName: String? = null,
    function: (SetValueToStorageAction.() -> Unit)? = null
): ActionData
```

## Parameters

| Parameter | Required | Description |
|-----------|:--------:|-------------|
| `name` | ✅ | Name of the variable of the test storage |
| `value` | one of two | The value to save; processed by the test storage placeholders |
| `element` | one of two | The element whose value is saved |
| `attributeName` | ❌ | Name of the attribute of the element whose value is saved instead of the text of the element |
| `locatorArgument(value: String)` | ❌ | Substitutes the value into the `%s` placeholder of the locator of the element |

## Usage example

```kotlin
// Saves a value
step("01", setValueToStorage("UserName", "Alex"))

// Saves the text of an element
step("02", setValueToStorage("OrderNumber", orderPage.orderNumberLabel))

// Saves the value of an attribute of an element
step("03", setValueToStorage("OrderId", orderPage.orderRow, "data-order-id"))

// Saves a value that contains another variable
step("04", setValueToStorage("FullName", "{UserName} Petrov"))

// Uses the saved variables in the following steps
step("05", setFieldValue(searchPage.searchEdit, "{OrderNumber}"))
```

## Notes

- the value is saved to the test storage of the current test and is available in the following steps as
  `{name}`;
- a call without a value and without an element makes the step `BROKEN` with the message about the missing
  parameter, an empty name makes the step `BROKEN` too;
- the value of an element is its text; on web the `value` attribute is used when the text is empty, so an
  input field is saved by its value; with `attributeName` the value of the specified attribute is saved
  instead;
- the variant with `elementName` accepts the name of an element of the current page; unlike the other
  string based overloads it is not deprecated, the variant with an `Element` object is still recommended;
