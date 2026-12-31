[English](../../en/actions/remove_app.md) | **Русский**

# Действие: removeApp

Удаляет мобильное приложение с устройства.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ✅ |

## Сигнатура

```kotlin
fun removeApp(bundleId: String? = null, function: (RemoveAppAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | Обязательный | Описание |
|----------|:------------:|----------|
| `bundleId` | ❌ | Идентификатор приложения: `appium:appPackage` в Android или `appium:bundleId` в iOS по умолчанию |

## Пример использования

```kotlin
// Удаляет приложение из конфигурации
step("01", removeApp())

step("02", isAppInstalled())
```

## Примечания

- приложение удаляется вместе с данными, поэтому следующий `installApp` или `openApp` устанавливает его снова;
- идентификаторы — это имя пакета в Android и bundle identifier в iOS, значение по умолчанию берётся из
  capabilities устройства;
- действие реализовано только мобильными драйверами, веб-драйвер выбрасывает `NotImplementedError`.
