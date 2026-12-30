/* Copyright 2026 DSTestRunner Contributors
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

import action.Action
import action.ActionData
import action.ActionResult
import action.ActionReturn
import action.helper.NetworkSpeed
import config.Localization
import driver.DriverSession

class SetNetworkSpeedAction(private val networkSpeed: NetworkSpeed) : ActionReturn(), Action {
    override fun getName(): String {
        return Localization.get("SetNetworkSpeedAction.DefaultName", networkSpeed.name)
    }

    override fun execute(): ActionResult {
        try {
            DriverSession.getSession().setNetworkSpeed(networkSpeed)
        } catch (e: Exception) {
            return broke(Localization.get("SetNetworkSpeedAction.GeneralError", e.message), e.stackTraceToString())
        }
        return pass()
    }

    override fun getParameters(): HashMap<String, String> {
        val parameters = HashMap<String, String>()
        parameters["networkSpeed"] = networkSpeed.name
        return parameters
    }
}

fun setNetworkSpeed(networkSpeed: NetworkSpeed, function: (SetNetworkSpeedAction.() -> Unit)? = null): ActionData {
    val startTime = System.currentTimeMillis()
    val action = SetNetworkSpeedAction(networkSpeed)
    function?.invoke(action)
    val result = action.execute()
    val parameters = action.getParameters()
    val name = action.run { customName.ifEmpty { getName() } }
    val stopTime = System.currentTimeMillis()
    return ActionData(result, parameters, name, startTime, stopTime)
}
