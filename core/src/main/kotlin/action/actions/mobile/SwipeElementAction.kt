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
import action.ElementAction
import action.helper.ActionHelper
import action.helper.Direction
import action.parameters
import action.runAction
import config.Localization
import driver.DriverSession
import test.page.Element

class SwipeElementAction(element: Element, private val direction: Direction) : ElementAction(element) {

    override fun getName(): String {
        return Localization.get("SwipeElementAction.DefaultName", element.displayName)
    }

    override fun perform(): ActionResult {
        val locator = resolveLocator() ?: return brokeEmptyLocator()
        DriverSession.getSession().swipeElement(locator, direction)
        return pass()
    }

    override fun getParameters(): Map<String, Any> {
        return super.getParameters() + parameters {
            "direction" to direction
        }
    }
}

/**
 * Swipes the element [element] in the given [direction].
 *
 * @param element the element to swipe
 * @param direction the direction of the swipe
 * @param function the block that configures the action before it runs
 */
fun swipeElement(element: Element, direction: Direction, function: (SwipeElementAction.() -> Unit)? = null): ActionData {
    return runAction(SwipeElementAction(element, direction), function)
}

/**
 * Swipes the element of the current page that is named [elementName] in the given [direction].
 *
 * The element is taken from the current page, so the step is broken when the page or the element
 * is not set.
 *
 * @param elementName the name of the element on the current page
 * @param direction the direction of the swipe
 * @param function the block that configures the action before it runs
 */
@Deprecated("Use an Element class object instead of a string")
fun swipeElement(elementName: String, direction: Direction, function: (SwipeElementAction.() -> Unit)? = null): ActionData {
    val (element, result) = ActionHelper().getElement(elementName)
    if (element != null)
        return swipeElement(element, direction, function)
    val name = Localization.get("SwipeElementAction.DefaultName", elementName)
    val time = System.currentTimeMillis()
    return ActionData(result!!, HashMap(), name, time, time)
}
