[English](../../en/actions/execute_javascript.md) | **Русский**

# Действие: executeJavaScript

Выполняет скрипт JavaScript на текущей странице.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ❌ | ❌ |

## Сигнатура

```kotlin
fun executeJavaScript(function: (ExecuteJavaScriptAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | Обязательный | Описание |
|----------|:------------:|----------|
| `script` | одно из двух | Текст скрипта; обрабатывается плейсхолдерами хранилища теста |
| `jsFile` | одно из двух | Имя файла со скриптом в каталоге `js/` ресурсов |
| `jsFileParameter(param: String, value: String)` | ❌ | Подставляет значение в плейсхолдер `{param}` файла скрипта |

## Пример использования

```kotlin
// Скрипт в шаге
step("01", executeJavaScript {
    script = "window.scrollTo(0, document.body.scrollHeight);"
})

// Скрипт в resources/js/ с параметром
step("02", executeJavaScript {
    jsFile = "set_local_storage.js"
    jsFileParameter("token", "{AuthToken}")
})

// Подготавливает состояние страницы для следующих проверок
step("03", executeJavaScript {
    script = "localStorage.setItem('agreed', 'true');"
})

// Скрипт со значением из хранилища теста
step("04", executeJavaScript {
    script = "document.querySelector('#search').value = '{SearchQuery}';"
})
```

## Примечания

- скрипт выполняется методом `executeJavaScript` драйвера, значение, которое вернул скрипт, в тест не
  передаётся: скрипт используется для изменения состояния страницы, читайте состояние действиями над элементами,
  например `checkElementValue` или `setValueToStorage`;
- пустой скрипт делает шаг `BROKEN` с сообщением о пустом скрипте;
- текст `script` обрабатывается плейсхолдерами хранилища теста, файл `jsFile` обрабатывается только значениями
  `jsFileParameter`;
- действие реализовано только веб-драйвером, мобильные драйверы выбрасывают `NotImplementedError`.
