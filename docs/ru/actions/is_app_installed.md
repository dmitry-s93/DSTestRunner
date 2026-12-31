[English](../../en/actions/is_app_installed.md) | **Русский**

# Действие: isAppInstalled

Проверяет, что мобильное приложение установлено на устройстве.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ✅ |

## Сигнатура

```kotlin
fun isAppInstalled(bundleId: String? = null, function: (IsAppInstalledAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | Обязательный | Описание |
|----------|:------------:|----------|
| `bundleId` | ❌ | Идентификатор приложения: `appium:appPackage` в Android или `appium:bundleId` в iOS по умолчанию |

## Пример использования

```kotlin
step("01", isAppInstalled())

// Другое приложение
step("02", isAppInstalled("com.example.app"))
```

## Примечания

- шаг становится `FAILED`, когда приложение не установлено, и проходит, когда оно установлено;
- идентификаторы — это имя пакета в Android и bundle identifier в iOS, значение по умолчанию берётся из
  capabilities устройства;
- действие реализовано только мобильными драйверами, веб-драйвер выбрасывает `NotImplementedError`.
