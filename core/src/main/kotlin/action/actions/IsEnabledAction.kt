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
import action.runAction
import config.Localization
import driver.DriverSession
import test.page.Element

class IsEnabledAction(element: Element) : ElementAction(element) {

    override fun getName(): String {
        return Localization.get("IsEnabledAction.DefaultName", element.displayName)
    }

    override fun perform(): ActionResult {
        val locator = resolveLocator() ?: return brokeEmptyLocator()
        if (!DriverSession.getSession().isEnabled(locator))
            return fail(Localization.get("IsEnabledAction.ElementIsNotEnabled"))
        return pass()
    }
}

/**
 * Checks if [element] is enabled
 *
 * @param element the element that is expected to be enabled
 * @param function the block that configures the action before it runs
 */
fun isEnabled(element: Element, function: (IsEnabledAction.() -> Unit)? = null): ActionData {
    return runAction(IsEnabledAction(element), function)
}

/**
 * Checks if the element of the current page that is named [elementName] is enabled.
 *
 * The element is taken from the current page, so the step is broken when the page or the element
 * is not set.
 *
 * @param elementName the name of the element on the current page
 * @param function the block that configures the action before it runs
 */
@Deprecated("Use an Element class object instead of a string")
fun isEnabled(elementName: String, function: (IsEnabledAction.() -> Unit)? = null): ActionData {
    val (element, result) = ActionHelper().getElement(elementName)
    if (element != null)
        return isEnabled(element, function)
    val name = Localization.get("IsEnabledAction.DefaultName", elementName)
    val time = System.currentTimeMillis()
    return ActionData(result!!, HashMap(), name, time, time)
}
