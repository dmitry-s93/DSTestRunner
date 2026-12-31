**English** | [Русский](../../ru/actions/set_location.md)

# Action: setLocation

Sets the location of the mobile device.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ✅ |

## Signature

```kotlin
fun setLocation(latitude: Double, longitude: Double, function: (SetLocationAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Required | Description |
|-----------|:--------:|-------------|
| `latitude` | ✅ | Latitude of the location in decimal degrees |
| `longitude` | ✅ | Longitude of the location in decimal degrees |

## Usage example

```kotlin
step("01", setLocation(55.7558, 37.6173))
step("02", checkLocation(55.7558, 37.6173))
```

## Notes

- the location is set through the location service of Appium, the application must have the permission to
  read the location;
- the action changes the location of the whole device, the value is kept until another `setLocation` call;
- the action is implemented only by the mobile drivers, the web driver raises `NotImplementedError`.
