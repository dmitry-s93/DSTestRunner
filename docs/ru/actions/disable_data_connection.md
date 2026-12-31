[English](../../en/actions/disable_data_connection.md) | **Русский**

# Действие: disableDataConnection

Отключает передачу данных мобильной сети устройства.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ❌ |

## Сигнатура

```kotlin
fun disableDataConnection(function: (DisableDataConnectionAction.() -> Unit)? = null): ActionData
```

## Пример использования

```kotlin
step("01", disableDataConnection())
step("02", isExist(mainPage.offlineBanner))
step("03", enableDataConnection())
```

## Примечания

- передача данных отключается через состояние соединения Appium, соединение переключается только тогда, когда
  передача данных включена;
- настройка — это состояние устройства, поэтому она сохраняется до следующего вызова `enableDataConnection`:
  вызывайте действие и в `after`, когда тест может упасть после него;
- у действия нет параметров; оно реализовано только драйвером Android, веб-драйвер и драйвер iOS выбрасывают
  `NotImplementedError`.
