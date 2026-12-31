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
import action.ElementAction
import action.helper.ActionHelper
import action.parameters
import action.runAction
import config.Localization
import driver.DriverSession
import test.page.Element

class IsExistAction(element: Element) : ElementAction(element) {
    var scrollToFindElement: Boolean? = null
    var waitAtMostMillis: Long? = null

    override fun getName(): String {
        return Localization.get("IsExistAction.DefaultName", element.displayName)
    }

    override fun perform(): ActionResult {
        val locator = resolveLocator() ?: return brokeEmptyLocator()
        if (!DriverSession.getSession().isExist(locator, scrollToFindElement, waitAtMostMillis))
            return fail(Localization.get("IsExistAction.ElementIsMissing"))
        return pass()
    }

    override fun getParameters(): Map<String, Any> {
        return super.getParameters() + parameters {
            "waitAtMostMillis" to waitAtMostMillis
        }
    }
}

/**
 * Checks for the presence of the [element] on the page
 *
 * @param element the element that is expected to be present on the page
 * @param function the block that configures the action before it runs
 */
fun isExist(element: Element, function: (IsExistAction.() -> Unit)? = null): ActionData {
    return runAction(IsExistAction(element), function)
}

/**
 * Checks for the presence of the element of the current page that is named [elementName].
 *
 * The element is taken from the current page, so the step is broken when the page or the element
 * is not set.
 *
 * @param elementName the name of the element on the current page
 * @param function the block that configures the action before it runs
 */
@Deprecated("Use an Element class object instead of a string")
fun isExist(elementName: String, function: (IsExistAction.() -> Unit)? = null): ActionData {
    val (element, result) = ActionHelper().getElement(elementName)
    if (element != null)
        return isExist(element, function)
    val name = Localization.get("IsExistAction.DefaultName", elementName)
    val time = System.currentTimeMillis()
    return ActionData(result!!, HashMap(), name, time, time)
}
