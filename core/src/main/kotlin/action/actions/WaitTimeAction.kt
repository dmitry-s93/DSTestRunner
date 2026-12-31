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

package action.actions

import action.ActionData
import action.ActionResult
import action.BaseAction
import action.parameters
import action.runAction
import config.Localization

class WaitTimeAction(private val millis: Long) : BaseAction() {
    override fun getName(): String {
        return Localization.get("WaitTimeAction.DefaultName", millis)
    }

    override fun perform(): ActionResult {
        Thread.sleep(millis)
        return pass()
    }

    override fun getParameters(): Map<String, Any> {
        return parameters {
            "millis" to millis
        }
    }
}

/**
 * Waits [millis] milliseconds
 *
 * @param millis the time to wait in milliseconds
 * @param function the block that configures the action before it runs
 */
fun waitTime(millis: Long, function: (WaitTimeAction.() -> Unit)? = null): ActionData {
    return runAction(WaitTimeAction(millis), function)
}
