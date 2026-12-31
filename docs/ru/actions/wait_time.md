[English](../../en/actions/wait_time.md) | **Русский**

# Действие: waitTime

Ожидает указанное время в миллисекундах.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Сигнатура

```kotlin
fun waitTime(millis: Long, function: (WaitTimeAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | Обязательный | Описание |
|----------|:------------:|----------|
| `millis` | ✅ | Время ожидания в миллисекундах |

## Пример использования

```kotlin
step("01", waitTime(2500))
step("02", checkElementValue(profilePage.balanceLabel, "100"))
```

## Примечания

- поток теста приостанавливается на `millis` миллисекунд;
- действие ждёт только истечения времени, оно не проверяет состояние страницы: предпочитайте `isExist`,
  `isNotExist` и `checkElementValue` с `waitForExpectedValue()`, когда можно дождаться условия;
- у действия нет других параметров.
