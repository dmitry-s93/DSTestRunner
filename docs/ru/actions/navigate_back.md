[English](../../en/actions/navigate_back.md) | **Русский**

# Действие: navigateBack

Возвращается на предыдущую страницу или экран.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ❌ |

## Сигнатура

```kotlin
fun navigateBack(function: (NavigateBackAction.() -> Unit)? = null): ActionData
```

## Пример использования

```kotlin
step("01", navigateBack())
step("02", checkLoadPage(loginPage))
```

## Примечания

- в вебе действие вызывает `back()` истории браузера, в Android — кнопку «Назад» устройства;
- у действия нет параметров;
- драйвер iOS действие не реализует: вызов выбрасывает `NotImplementedError`, который прерывает тест и не
  преобразуется в шаг `BROKEN`. В iOS возвращайтесь назад нажатием `click` на кнопку возврата экрана.
