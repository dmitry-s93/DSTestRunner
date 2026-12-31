**English** | [Русский](../../ru/actions/check_location.md)

# Action: checkLocation

Checks the current location of the mobile device.

| Web | Android | iOS |
|:---:|:-------:|:---:|
| ❌ | ✅ | ✅ |

## Signature

```kotlin
fun checkLocation(latitude: Double, longitude: Double, function: (CheckLocationAction.() -> Unit)? = null): ActionData
```

## Parameters

| Parameter | Required | Description |
|-----------|:--------:|-------------|
| `latitude` | ✅ | Expected latitude in decimal degrees |
| `longitude` | ✅ | Expected longitude in decimal degrees |
| `maxDistanceInMeters` | ❌ | Allowed distance between the current and the expected location in meters, 10.0 by default |

## Usage example

```kotlin
step("01", checkLocation(55.7558, 37.6173))

// The location service returns a point with an error of several tens of meters
step("02", checkLocation(55.7558, 37.6173) {
    maxDistanceInMeters = 50.0
})
```

## Notes

- the step waits up to 10 seconds for the location to be within `maxDistanceInMeters` from the expected one;
- the distance is calculated by the haversine formula, both the current and the expected coordinates are
  written to the parameters of the step;
- the step becomes `FAILED` when the location does not match within the timeout;
- the action is implemented only by the mobile drivers, the web driver raises `NotImplementedError`.
