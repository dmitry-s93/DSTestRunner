**English** | [Русский](../../ru/actions/dismiss_alert.md)

# Action: dismissAlert

Dismisses the alert of the mobile application.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ⚠️ `buttonLabel` is ignored | ✅ |

## Signature

```kotlin
fun dismissAlert(buttonLabel: String? = null, function: (DismissAlertAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Required | Description |
|-----------|:--------:|-------------|
| `buttonLabel` | ❌ | Label of the button to press, supported only on iOS |

## Usage example

```kotlin
// Android and iOS: the default dismiss button
step("01", dismissAlert())

// iOS: the button with the specified label
step("02", dismissAlert("Don't Allow"))
```

## Notes

- on Android the alert is dismissed with the `dismiss()` call of the alert API, the `buttonLabel` parameter is
  ignored and a warning is written to the log;
- on iOS the button with the specified label is pressed through the `mobile: alert` command of Appium, a
  label that is not found fails the step;
- the alert is waited up to `pageLoadTimeout`, an absent alert makes the step `BROKEN` with the error of the
  driver;
- the action is implemented only by the mobile drivers, the web driver raises `NotImplementedError`.
