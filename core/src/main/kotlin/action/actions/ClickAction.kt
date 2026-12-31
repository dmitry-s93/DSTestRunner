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

class ClickAction(element: Element) : ElementAction(element) {
    var scrollToFindElement: Boolean? = null

    override fun getName(): String {
        return Localization.get("ClickAction.DefaultName", element.displayName)
    }

    override fun perform(): ActionResult {
        val locator = resolveLocator() ?: return brokeEmptyLocator()
        DriverSession.getSession().click(locator, scrollToFindElement)
        return pass()
    }
}

/**
 * Clicks on the element [element] of the current page.
 *
 * @param element the element to click on
 * @param function the block that configures the action before it runs, for example sets the name of the step
 */
fun click(element: Element, function: (ClickAction.() -> Unit)? = null): ActionData {
    return runAction(ClickAction(element), function)
}

/**
 * Clicks on the element of the current page that is named [elementName].
 *
 * The element is taken from the current page, so the step is broken when the page or the element
 * is not set.
 *
 * @param elementName the name of the element on the current page
 * @param function the block that configures the action before it runs, for example sets the name of the step
 */
@Deprecated("Use an Element class object instead of a string")
fun click(elementName: String, function: (ClickAction.() -> Unit)? = null): ActionData {
    val (element, result) = ActionHelper().getElement(elementName)
    if (element != null)
        return click(element, function)
    val name = Localization.get("ClickAction.DefaultName", elementName)
    val time = System.currentTimeMillis()
    return ActionData(result!!, HashMap(), name, time, time)
}
