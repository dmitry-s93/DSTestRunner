**English** | [Русский](../../ru/actions/wait_time.md)

# Action: waitTime

Waits for the specified time in milliseconds.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ✅ | ✅ | ✅ |

## Signature

```kotlin
fun waitTime(millis: Long, function: (WaitTimeAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Required | Description |
|-----------|:--------:|-------------|
| `millis` | ✅ | Time to wait in milliseconds |

## Usage example

```kotlin
step("01", waitTime(2500))
step("02", checkElementValue(profilePage.balanceLabel, "100"))
```

## Notes

- the thread of the test is paused for `millis` milliseconds;
- the action waits for the elapsed time only, it does not check the state of the page: prefer `isExist`,
  `isNotExist` and `checkElementValue` with `waitForExpectedValue()` when a condition can be waited for;
- the action has no other parameters.
