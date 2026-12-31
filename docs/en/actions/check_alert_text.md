**English** | [Русский](../../ru/actions/check_alert_text.md)

# Action: checkAlertText

Checks the text of the alert of the mobile application.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ✅ |

## Signature

```kotlin
fun checkAlertText(text: String, function: (CheckAlertTextAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Required | Description |
|-----------|:--------:|-------------|
| `text` | ✅ | Expected text of the alert |
| `fullMatch` | ❌ | Requires the text of the alert to be equal to the specified text instead of containing it, `false` by default |

## Usage example

```kotlin
step("01", checkAlertText("Delete the record?"))

step("02", checkAlertText("Delete the record?") {
    fullMatch = true
})

step("03", acceptAlert())
```

## Notes

- by default the text of the alert must contain the specified text, with `fullMatch = true` it must be equal
  to it;
- the alert is waited up to `pageLoadTimeout` (web: `WebDriver.pageLoadTimeout`, mobile:
  `AppiumDriver.pageLoadTimeout`), an absent alert makes the step `BROKEN` with the error of the driver;
- the text of the alert is read through the alert API of Appium (`switchTo().alert()`), a native dialog of
  the platform is not an alert of the driver;
- the action is implemented only by the mobile drivers, the web driver raises `NotImplementedError`.
