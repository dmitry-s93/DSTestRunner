[English](../../en/actions/accept_alert.md) | **Русский**

# Действие: acceptAlert

Принимает оповещение мобильного приложения.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ⚠️ `buttonLabel` игнорируется | ✅ |

## Сигнатура

```kotlin
fun acceptAlert(buttonLabel: String? = null, function: (AcceptAlertAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | Обязательный | Описание |
|----------|:------------:|----------|
| `buttonLabel` | ❌ | Надпись кнопки, которую нужно нажать, поддерживается только в iOS |

## Пример использования

```kotlin
// Android и iOS: кнопка принятия по умолчанию
step("01", acceptAlert())

// iOS: кнопка с указанной надписью
step("02", acceptAlert("Allow"))

// Проверка текста оповещения перед его принятием
step("03", checkAlertText("Delete the record?"))
step("04", acceptAlert("Delete"))
```

## Примечания

- в Android оповещение принимается вызовом `accept()` API оповещений, параметр `buttonLabel` игнорируется, а
  в лог записывается предупреждение;
- в iOS кнопка с указанной надписью нажимается командой Appium `mobile: alert`, ошибка команды делает шаг
  `BROKEN`;
- оповещение ожидается до `pageLoadTimeout`, отсутствующее оповещение делает шаг `BROKEN` с ошибкой драйвера;
- действие реализовано только мобильными драйверами, веб-драйвер выбрасывает `NotImplementedError`.
