[English](../../en/actions/import_user.md) | **Русский**

# Действие: importUser

Импортирует пользователя из блока `UserList` конфигурации в хранилище теста.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Сигнатура

```kotlin
fun importUser(name: String, prefix: String, function: (ImportUserAction.() -> Unit)? = null): ActionData
```

## Параметры

| Параметр | Обязательный | Описание |
|----------|:------------:|----------|
| `name` | ✅ | Имя пользователя в блоке `UserList` конфигурации |
| `prefix` | ✅ | Префикс переменных хранилища теста |
| `function` | ❌ | Блок параметров, у действия нет собственных параметров |

## Пример использования

В конфигурации:

```json
{
  "UserList": {
    "StandardUser": {
      "login": "standard_user",
      "password": "secret_sauce"
    },
    "LockedUser": {
      "login": "locked_out_user",
      "password": "secret_sauce"
    }
  }
}
```

В тесте:

```kotlin
before {
    step("01_before", importUser("StandardUser", "user"))
    step("02_before", openBrowser(loginPage))
}

step("01", setFieldValue(loginPage.usernameEdit, "{user_login}"))
step("02", setFieldValue(loginPage.passwordEdit, "{user_password}"))
```

Это добавляет в хранилище теста две переменные:

- `user_login` со значением `standard_user`
- `user_password` со значением `secret_sauce`

## Примечания

- имена полей пользователя свободные: каждое поле записи `UserList` становится переменной с именем
  `<prefix>_<field>`;
- значения сохраняются только в хранилище теста текущего теста и доступны в следующих шагах как плейсхолдеры
  `{alias}`;
- имя пользователя, не найденное в блоке `UserList`, делает шаг `BROKEN` с сообщением об отсутствующем
  пользователе, пустое имя тоже делает шаг `BROKEN`;
- все поля пользователя записываются в параметры шага, поэтому они видны в отчёте.
