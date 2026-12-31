**English** | [Русский](../../ru/actions/accept_alert.md)

# Action: acceptAlert

Accepts the alert of the mobile application.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ⚠️ `buttonLabel` is ignored | ✅ |

## Signature

```kotlin
fun acceptAlert(buttonLabel: String? = null, function: (AcceptAlertAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Required | Description |
|-----------|:--------:|-------------|
| `buttonLabel` | ❌ | Label of the button to press, supported only on iOS |

## Usage example

```kotlin
// Android and iOS: the default accept button
step("01", acceptAlert())

// iOS: the button with the specified label
step("02", acceptAlert("Allow"))

// Checking the alert text before accepting it
step("03", checkAlertText("Delete the record?"))
step("04", acceptAlert("Delete"))
```

## Notes

- on Android the alert is accepted with the `accept()` call of the alert API, the `buttonLabel` parameter is
  ignored and a warning is written to the log;
- on iOS the button with the specified label is pressed through the `mobile: alert` command of Appium, an
  error of the command makes the step `BROKEN`;
- the alert is waited up to `pageLoadTimeout`, an absent alert makes the step `BROKEN` with the error of the
  driver;
- the action is implemented only by the mobile drivers, the web driver raises `NotImplementedError`.
