**English** | [Русский](../../ru/actions/import_user.md)

# Action: importUser

Imports the user from the `UserList` block of the configuration into the test storage.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Signature

```kotlin
fun importUser(name: String, prefix: String, function: (ImportUserAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Required | Description |
|-----------|:--------:|-------------|
| `name` | ✅ | Name of the user in the `UserList` block of the configuration |
| `prefix` | ✅ | Prefix of the variables of the test storage |
| `function` | ❌ | Block of parameters, the action has no parameters of its own |

## Usage example

In the configuration:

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

In the test:

```kotlin
before {
    step("01_before", importUser("StandardUser", "user"))
    step("02_before", openBrowser(loginPage))
}

step("01", setFieldValue(loginPage.usernameEdit, "{user_login}"))
step("02", setFieldValue(loginPage.passwordEdit, "{user_password}"))
```

This adds two variables to the test storage:

- `user_login` with the value `standard_user`
- `user_password` with the value `secret_sauce`

## Notes

- the names of the fields of a user are free: every field of the `UserList` entry becomes a variable with
  the name `<prefix>_<field>`;
- the values are saved to the test storage of the current test only and are available in the following
  steps as `{alias}` placeholders;
- a user name that is not found in the `UserList` block makes the step `BROKEN` with the message about the
  missing user, an empty name makes the step `BROKEN` too;
- all the fields of the user are written to the parameters of the step, so they are visible in the report.
