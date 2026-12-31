/* Copyright 2023 DSTestRunner Contributors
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
import action.runAction
import config.Localization
import driver.DriverSession

class CloseAppAction : BaseAction() {

    override fun getName(): String {
        return Localization.get("CloseAppAction.DefaultName")
    }

    override fun perform(): ActionResult {
        DriverSession.closeSession()
        return pass()
    }
}

/**
 * Closes the mobile app and ends the driver session
 *
 * @param function the block that configures the action before it runs
 */
fun closeApp(function: (CloseAppAction.() -> Unit)? = null): ActionData {
    return runAction(CloseAppAction(), function)
}
