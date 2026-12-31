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
import action.parameters
import action.runAction
import config.Localization
import driver.DriverSession

class IsAppInstalledAction(private var bundleId: String?) : BaseAction() {
    override fun getName(): String {
        return Localization.get("IsAppInstalledAction.DefaultName")
    }

    override fun perform(): ActionResult {
        if (!DriverSession.getSession().isAppInstalled(bundleId))
            return fail(Localization.get("IsAppInstalledAction.AppNotInstalled"))
        return pass()
    }

    override fun getParameters(): Map<String, Any> {
        return parameters {
            "bundleId" to bundleId
        }
    }
}

/**
 * Checks if the application is installed
 *
 * @param bundleId the identifier of the application; the application of the driver session is checked when it is not set
 * @param function the block that configures the action before it runs
 */
fun isAppInstalled(bundleId: String? = null, function: (IsAppInstalledAction.() -> Unit)? = null): ActionData {
    return runAction(IsAppInstalledAction(bundleId), function)
}
