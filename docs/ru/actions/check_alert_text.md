[English](../../en/actions/check_alert_text.md) | **Русский**

# Действие: checkAlertText

Проверяет текст оповещения мобильного приложения.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ✅ |

## Сигнатура

```kotlin
fun checkAlertText(text: String, function: (CheckAlertTextAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | Обязательный | Описание |
|----------|:------------:|----------|
| `text` | ✅ | Ожидаемый текст оповещения |
| `fullMatch` | ❌ | Требует, чтобы текст оповещения был равен указанному тексту, а не содержал его, по умолчанию `false` |

## Пример использования

```kotlin
step("01", checkAlertText("Delete the record?"))

step("02", checkAlertText("Delete the record?") {
    fullMatch = true
})

step("03", acceptAlert())
```

## Примечания

- по умолчанию текст оповещения должен содержать указанный текст, а при `fullMatch = true` — быть равен ему;
- оповещение ожидается до `pageLoadTimeout` (веб: `WebDriver.pageLoadTimeout`, мобильные:
  `AppiumDriver.pageLoadTimeout`), отсутствующее оповещение делает шаг `BROKEN` с ошибкой драйвера;
- текст оповещения читается через API оповещений Appium (`switchTo().alert()`), нативный диалог платформы не
  является оповещением драйвера;
- действие реализовано только мобильными драйверами, веб-драйвер выбрасывает `NotImplementedError`.
