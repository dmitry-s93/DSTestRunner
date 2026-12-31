[English](../../en/actions/terminate_app.md) | **Русский**

# Действие: terminateApp

Завершает работу мобильного приложения.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ✅ |

## Сигнатура

```kotlin
fun terminateApp(bundleId: String? = null, function: (TerminateAppAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | Обязательный | Описание |
|----------|:------------:|----------|
| `bundleId` | ❌ | Идентификатор приложения: `appium:appPackage` в Android или `appium:bundleId` в iOS по умолчанию |

## Пример использования

```kotlin
// Завершает работу приложения из конфигурации
step("01", terminateApp())

// Проверяет, что приложение запускается с нуля
step("02", terminateApp())
step("03", activateApp())
step("04", checkLoadPage(splashPage))
```

## Примечания

- приложение завершается, но сессия драйвера остаётся открытой: следующий шаг продолжает работать с устройством;
- идентификаторы — это имя пакета в Android и bundle identifier в iOS, значение по умолчанию берётся из
  capabilities устройства;
- действие реализовано только мобильными драйверами, веб-драйвер выбрасывает `NotImplementedError`.
