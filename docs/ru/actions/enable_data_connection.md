[English](../../en/actions/enable_data_connection.md) | **Русский**

# Действие: enableDataConnection

Включает передачу данных мобильной сети устройства.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ❌ |

## Сигнатура

```kotlin
fun enableDataConnection(function: (EnableDataConnectionAction.() -> Unit)? = null): ActionData
```

## Пример использования

```kotlin
after {
    step("01_after", enableDataConnection())
    step("02_after", closeApp())
}
```

## Примечания

- передача данных включается через состояние соединения Appium, соединение переключается только тогда, когда
  передача данных отключена;
- состояние соединения общее для тестов одного устройства: действие полезно в `after` теста, который отключает
  соединение;
- у действия нет параметров; оно реализовано только драйвером Android, веб-драйвер и драйвер iOS выбрасывают
  `NotImplementedError`.
