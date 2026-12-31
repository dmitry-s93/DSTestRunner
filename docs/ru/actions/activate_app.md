[English](../../en/actions/activate_app.md) | **Русский**

# Действие: activateApp

Активирует мобильное приложение.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ✅ |

## Сигнатура

```kotlin
fun activateApp(bundleId: String? = null, function: (ActivateAppAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | Обязательный | Описание |
|----------|:------------:|----------|
| `bundleId` | ❌ | Идентификатор приложения: `appium:appPackage` в Android или `appium:bundleId` в iOS по умолчанию |

## Пример использования

```kotlin
// Возврат в приложение после того, как в фокусе было другое приложение
step("01", activateApp())

// Активирует другое приложение
step("02", activateApp("com.android.settings"))
```

## Примечания

- приложение запускается или выводится на передний план, состояние его экранов сохраняется;
- идентификаторы — это имя пакета в Android (`com.example.app`) и bundle identifier в iOS (`com.example.app`),
  значение по умолчанию берётся из capabilities устройства;
- действие реализовано только мобильными драйверами, веб-драйвер выбрасывает `NotImplementedError`.
