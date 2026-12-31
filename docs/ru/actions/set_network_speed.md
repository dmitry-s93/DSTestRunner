[English](../../en/actions/set_network_speed.md) | **Русский**

# Действие: setNetworkSpeed

Задаёт режим пропускной способности сети устройства или эмулятора Android.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ❌ |

## Сигнатура

```kotlin
fun setNetworkSpeed(networkSpeed: NetworkSpeed, function: (SetNetworkSpeedAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | По умолчанию | Описание |
|----------|--------------|----------|
| `networkSpeed` | — | Режим пропускной способности сетевого соединения: `NetworkSpeed.GSM`, `NetworkSpeed.SCSD`, `NetworkSpeed.GPRS`, `NetworkSpeed.EDGE`, `NetworkSpeed.UMTS`, `NetworkSpeed.HSDPA`, `NetworkSpeed.LTE`, `NetworkSpeed.EVDO` или `NetworkSpeed.FULL` |

Пропускная способность режимов взята из параметра `-netspeed` эмулятора Android:

| Режим | Пропускная способность (отдача / приём) |
|-------|-----------------------------------------|
| `NetworkSpeed.GSM` | GSM/CSD: 14.4 кбит/с / 14.4 кбит/с |
| `NetworkSpeed.SCSD` | HSCSD: 14.4 кбит/с / 57.6 кбит/с |
| `NetworkSpeed.GPRS` | GPRS: 28.8 кбит/с / 57.6 кбит/с |
| `NetworkSpeed.EDGE` | EDGE/EGPRS: 473.6 кбит/с / 473.6 кбит/с |
| `NetworkSpeed.UMTS` | UMTS/3G: 384.0 кбит/с / 384.0 кбит/с |
| `NetworkSpeed.HSDPA` | HSDPA: 5760.0 кбит/с / 13 980.0 кбит/с |
| `NetworkSpeed.LTE` | LTE: 58 000 кбит/с / 173 000 кбит/с |
| `NetworkSpeed.EVDO` | EVDO: 75 000 кбит/с / 280 000 кбит/с |
| `NetworkSpeed.FULL` | Без ограничения, режим по умолчанию |

## Пример использования

```kotlin
step("01", setNetworkSpeed(NetworkSpeed.LTE))
step("02", click(mainPage.refreshButton))
after {
    step("01_after", setNetworkSpeed(NetworkSpeed.FULL))
}
```

## Примечания

- режим задаётся командой эмулятора Appium `mobile: networkSpeed`, константа действия передаётся в команду как
  та же константа перечисления Appium;
- режим — это состояние устройства, поэтому он сохраняется до следующего вызова `setNetworkSpeed`: вызывайте
  действие и в `after`, когда тест может упасть после него;
- действие реализовано только драйвером Android, веб-драйвер и драйвер iOS выбрасывают
  `NotImplementedError`.
