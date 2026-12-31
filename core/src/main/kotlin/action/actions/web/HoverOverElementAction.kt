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

package action.actions.web

import action.ActionData
import action.ActionResult
import action.ElementAction
import action.helper.ActionHelper
import action.runAction
import config.Localization
import driver.DriverSession
import test.page.Element

class HoverOverElementAction(element: Element) : ElementAction(element) {

    override fun getName(): String {
        return Localization.get("HoverOverElementAction.DefaultName", element.displayName)
    }

    override fun perform(): ActionResult {
        val locator = resolveLocator() ?: return brokeEmptyLocator()
        DriverSession.getSession().hoverOverElement(locator)
        return pass()
    }
}

/**
 * Moves the cursor over an element
 *
 * @param element the element to move the cursor over
 * @param function the block that configures the action before it runs
 */
fun hoverOverElement(element: Element, function: (HoverOverElementAction.() -> Unit)? = null): ActionData {
    return runAction(HoverOverElementAction(element), function)
}

/**
 * Moves the cursor over the element of the current page that is named [elementName].
 *
 * The element is taken from the current page, so the step is broken when the page or the element
 * is not set.
 *
 * @param elementName the name of the element on the current page
 * @param function the block that configures the action before it runs
 */
@Deprecated("Use an Element class object instead of a string")
fun hoverOverElement(elementName: String, function: (HoverOverElementAction.() -> Unit)? = null): ActionData {
    val (element, result) = ActionHelper().getElement(elementName)
    if (element != null)
        return hoverOverElement(element, function)
    val name = Localization.get("HoverOverElementAction.DefaultName", elementName)
    val time = System.currentTimeMillis()
    return ActionData(result!!, HashMap(), name, time, time)
}
