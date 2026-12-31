**English** | [Русский](../../ru/actions/execute_sql.md)

# Action: executeSql

Executes an SQL query on a database of the `DatabaseList` block of the configuration.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Signature

```kotlin
fun executeSql(databaseName: String, function: (ExecuteSqlAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Required | Description |
|-----------|:--------:|-------------|
| `databaseName` | ✅ | Name of the database in the `DatabaseList` block of the configuration |
| `sql` | one of two | Text of the SQL query; processed by the test storage placeholders |
| `sqlFile` | one of two | Name of a file with the SQL query in the `sql/` directory of the resources |
| `sqlFileParameter(param: String, value: String)` | ❌ | Substitutes the value into the `{param}` placeholder of the SQL file |
| `resultAlias` | ❌ | Name of the variable of the test storage for the result of the query |

## Usage example

In the configuration:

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

In the test:

```kotlin
// Reads a value and saves it to the test storage
step("01", executeSql("TestDatabase1") {
    sql = "SELECT id FROM users WHERE login = 'alex';"
    resultAlias = "UserId"
})

// Uses the saved value in another query
step("02", executeSql("TestDatabase1") {
    sql = "DELETE FROM orders WHERE user_id = '{UserId}';"
})

// Runs a query from a file in resources/sql/ with a parameter
step("03", executeSql("TestDatabase1") {
    sqlFile = "delete_orders_by_user.sql"
    sqlFileParameter("user_id", "{UserId}")
})
```

## Notes

- the query is executed as is, the result is not returned to the test except by `resultAlias`;
- with `resultAlias` the value of the first column of the first row of the query result is saved to the test
  storage, an empty result makes the step `BROKEN` with the message about the missing result;
- the text of `sql` is processed by the test storage placeholders, a file with `sqlFile` is processed only by
  the values of `sqlFileParameter`;
- a connection is opened for every call with the `url`, `username` and `password` of the database from the
  `DatabaseList` block; a database name that is not in the block makes the step `BROKEN`, a failed
  connection makes the step `BROKEN` with the error of the JDBC driver;
- the action is available on all platforms: it does not need a driver session and can be called before
  `openBrowser` or `openApp`.
