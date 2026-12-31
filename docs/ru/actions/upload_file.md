[English](../../en/actions/upload_file.md) | **Русский**

# Действие: uploadFile

Загружает файл в поле загрузки файла.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ❌ | ❌ |

## Сигнатура

```kotlin
fun uploadFile(element: Element, filePath: String, function: (UploadFileAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | По умолчанию | Описание |
|----------|--------------|----------|
| `element` | — | Поле загрузки файла (`<input type="file">`) |
| `filePath` | — | Путь к файлу на машине запуска тестов; обрабатывается плейсхолдерами хранилища теста |
| `locatorArgument(value: String)` | — | Подставляет значение в плейсхолдер `%s` локатора |

## Пример использования

```kotlin
step("01", uploadFile(formPage.uploadInput, "/home/user/images/flower.png"))

// Путь берётся из хранилища теста
step("02", uploadFile(formPage.uploadInput, "{ImagePath}"))
```

## Примечания

- файл должен существовать на машине, где выполняются тесты: путь передаётся браузеру через WebDriver, поэтому
  это путь машины сервера Selenium;
- поле ищется, даже когда оно скрыто, видимость элемента не проверяется;
- имя шага содержит имя файла, а не весь путь;
- устаревшая перегрузка `uploadFile(elementName, filePath)` принимает имя элемента текущей страницы.
