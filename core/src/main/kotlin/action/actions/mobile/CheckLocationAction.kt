/* Copyright 2024 DSTestRunner Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package action.actions.mobile

import action.ActionData
import action.ActionResult
import action.BaseAction
import action.parameters
import action.runAction
import config.Localization
import driver.DriverSession
import org.awaitility.Awaitility
import org.awaitility.core.ConditionTimeoutException
import java.time.Duration
import kotlin.math.*

class CheckLocationAction(private val latitude: Double, private val longitude: Double) : BaseAction() {
    private var currentLatitude: Double = 0.0
    private var currentLongitude: Double = 0.0
    private var distance : Double = 0.0
    @Suppress("MemberVisibilityCanBePrivate")
    var maxDistanceInMeters: Double = 10.0

    override fun getName(): String {
        return Localization.get("CheckLocationAction.DefaultName")
    }

    override fun perform(): ActionResult {
        try {
            val driverSession = DriverSession.getSession()
            Awaitility.await()
                .atLeast(Duration.ofMillis(0))
                .pollDelay(Duration.ofMillis(100))
                .atMost(Duration.ofMillis(10000))
                .until {
                    val currentLocation = driverSession.getLocation()
                    currentLatitude = currentLocation.latitude
                    currentLongitude = currentLocation.longitude
                    distance = calculateDistance(currentLatitude, currentLongitude, latitude, longitude) * 1000
                    distance <= maxDistanceInMeters
                }
        } catch (_: ConditionTimeoutException) {
            return fail(Localization.get("CheckLocationAction.LocationIsNotAsExpected", distance))
        }
        return pass()
    }

    override fun getParameters(): Map<String, Any> {
        return parameters {
            "expectedLatitude" to latitude
            "expectedLongitude" to longitude
            "currentLatitude" to currentLatitude
            "currentLongitude" to currentLongitude
            "distanceBetweenPoints" to distance
            "maxDistanceInMeters" to maxDistanceInMeters
        }
    }

    /**
     * Determines distances using the haversine formula
     */
    private fun calculateDistance(latitude1: Double, longitude1: Double, latitude2: Double, longitude2: Double): Double {
        val radius = 6372.8 // in kilometers
        val lat1 = Math.toRadians(latitude1)
        val lat2 = Math.toRadians(latitude2)
        val dLat = Math.toRadians(latitude2 - latitude1)
        val dLon = Math.toRadians(longitude2 - longitude1)
        return 2 * radius * asin(sqrt(sin(dLat / 2).pow(2.0) + sin(dLon / 2).pow(2.0) * cos(lat1) * cos(lat2)))
    }
}

/**
 * Checks the current location of the mobile device ([latitude] and [longitude])
 *
 * The location of the device is requested up to 10 seconds until it is within
 * `maxDistanceInMeters` of the expected point.
 *
 * @param latitude the expected latitude of the device
 * @param longitude the expected longitude of the device
 * @param function the block that configures the action before it runs
 */
fun checkLocation(latitude: Double, longitude: Double, function: (CheckLocationAction.() -> Unit)? = null): ActionData {
    return runAction(CheckLocationAction(latitude, longitude), function)
}
