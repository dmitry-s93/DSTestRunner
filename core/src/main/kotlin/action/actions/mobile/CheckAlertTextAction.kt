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

class CheckAlertTextAction(private val text: String) : BaseAction() {
    private var alertText: String? = null
    @Suppress("MemberVisibilityCanBePrivate")
    var fullMatch = false

    override fun getName(): String {
        return Localization.get("CheckAlertTextAction.DefaultName")
    }

    override fun perform(): ActionResult {
        alertText = DriverSession.getSession().getAlertText()
        if (fullMatch) {
            if (alertText != text)
                return fail(Localization.get("CheckAlertTextAction.ValueDoesNotMatchExpected", alertText, text))
        } else {
            if (!alertText!!.contains(text))
                return fail(Localization.get("CheckAlertTextAction.ValueDoesNotContainText", text))
        }
        return pass()
    }

    override fun getParameters(): Map<String, Any> {
        return parameters {
            "text" to text
            "alertText" to alertText
        }
    }
}

/**
 * Checks the alert text
 *
 * @param text the text that the alert is expected to contain, or to be equal to when `fullMatch` is set
 * @param function the block that configures the action before it runs
 */
fun checkAlertText(text: String, function: (CheckAlertTextAction.() -> Unit)? = null): ActionData {
    return runAction(CheckAlertTextAction(text), function)
}
