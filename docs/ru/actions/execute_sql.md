[English](../../en/actions/execute_sql.md) | **Русский**

# Действие: executeSql

Выполняет SQL-запрос к базе данных из блока `DatabaseList` конфигурации.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Сигнатура

```kotlin
fun executeSql(databaseName: String, function: (ExecuteSqlAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | Обязательный | Описание |
|----------|:------------:|----------|
| `databaseName` | ✅ | Имя базы данных в блоке `DatabaseList` конфигурации |
| `sql` | одно из двух | Текст SQL-запроса; обрабатывается плейсхолдерами хранилища теста |
| `sqlFile` | одно из двух | Имя файла с SQL-запросом в каталоге `sql/` ресурсов |
| `sqlFileParameter(param: String, value: String)` | ❌ | Подставляет значение в плейсхолдер `{param}` файла SQL |
| `resultAlias` | ❌ | Имя переменной хранилища теста для результата запроса |

## Пример использования

В конфигурации:

```json
{
  "DatabaseList": {
    "TestDatabase1": {
      "url": "jdbc:postgresql://db_host_1:5432/db_1",
      "username": "db_user_1",
      "password": "db_password_1",
      "description": "Test database 1"
    }
  }
}
```

В тесте:

```kotlin
// Читает значение и сохраняет его в хранилище теста
step("01", executeSql("TestDatabase1") {
    sql = "SELECT id FROM users WHERE login = 'alex';"
    resultAlias = "UserId"
})

// Использует сохранённое значение в другом запросе
step("02", executeSql("TestDatabase1") {
    sql = "DELETE FROM orders WHERE user_id = '{UserId}';"
})

// Выполняет запрос из файла в resources/sql/ с параметром
step("03", executeSql("TestDatabase1") {
    sqlFile = "delete_orders_by_user.sql"
    sqlFileParameter("user_id", "{UserId}")
})
```

## Примечания

- запрос выполняется как есть, результат в тест не возвращается, кроме как через `resultAlias`;
- с `resultAlias` значение первого столбца первой строки результата запроса сохраняется в хранилище теста,
  пустой результат делает шаг `BROKEN` с сообщением об отсутствующем результате;
- текст `sql` обрабатывается плейсхолдерами хранилища теста, файл `sqlFile` обрабатывается только значениями
  `sqlFileParameter`;
- соединение открывается для каждого вызова с `url`, `username` и `password` базы данных из блока
  `DatabaseList`; имя базы данных, которого нет в блоке, делает шаг `BROKEN`, неудачное соединение делает шаг
  `BROKEN` с ошибкой JDBC-драйвера;
- действие доступно на всех платформах: ему не нужна сессия драйвера, и его можно вызвать до `openBrowser` или
  `openApp`.
