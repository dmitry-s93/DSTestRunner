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

package action.actions

import action.ActionData
import action.ActionResult
import action.ElementAction
import action.helper.ActionHelper
import action.runAction
import config.Localization
import driver.DriverSession
import test.page.Element
import java.awt.Point

enum class ActionType {
    PAUSE,
    POINTER_DOWN,
    POINTER_UP,
    POINTER_MOVE
}

class TouchAction(val actionType: ActionType, val point: Point? = null, val millis: Long? = null)

class PerformTouchAction(element: Element) : ElementAction(element) {
    private val touchActions: MutableList<MutableList<TouchAction>> = mutableListOf()

    override fun getName(): String {
        return Localization.get("PerformTouchAction.DefaultName", element.displayName)
    }

    override fun perform(): ActionResult {
        val locator = resolveLocator() ?: return brokeEmptyLocator()
        DriverSession.getSession().performTouchAction(locator, touchActions)
        return pass()
    }

    fun addAction(actionList: PointerActionFactory) {
        touchActions.add(actionList.actions)
    }

    fun pointer(): PointerActionFactory {
        return PointerActionFactory()
    }

    class PointerActionFactory(val actions: MutableList<TouchAction> = mutableListOf()) {
        fun pause(millis: Long = 500): PointerActionFactory {
            actions.add(TouchAction(ActionType.PAUSE, millis = millis))
            return PointerActionFactory(actions)
        }

        fun down(): PointerActionFactory {
            actions.add(TouchAction(ActionType.POINTER_DOWN))
            return PointerActionFactory(actions)
        }

        fun up(): PointerActionFactory {
            actions.add(TouchAction(ActionType.POINTER_UP))
            return PointerActionFactory(actions)
        }

        fun move(x: Int, y: Int, millis: Long? = null): PointerActionFactory {
            actions.add(TouchAction(ActionType.POINTER_MOVE, point = Point(x, y), millis = millis))
            return PointerActionFactory(actions)
        }

        fun click(x: Int, y: Int): PointerActionFactory {
            actions.add(TouchAction(ActionType.POINTER_MOVE, point = Point(x, y)))
            actions.add(TouchAction(ActionType.POINTER_DOWN))
            actions.add(TouchAction(ActionType.POINTER_UP))
            return PointerActionFactory(actions)
        }

        fun clickAndMove(startX: Int, startY: Int, endX: Int, endY: Int, millis: Long? = null): PointerActionFactory {
            actions.add(TouchAction(ActionType.POINTER_MOVE, point = Point(startX, startY)))
            actions.add(TouchAction(ActionType.POINTER_DOWN))
            actions.add(TouchAction(ActionType.POINTER_MOVE, point = Point(endX, endY), millis = millis))
            actions.add(TouchAction(ActionType.POINTER_UP))
            return PointerActionFactory(actions)
        }

        fun longPress(x: Int, y: Int, millis: Long? = 500): PointerActionFactory {
            actions.add(TouchAction(ActionType.POINTER_MOVE, point = Point(x, y)))
            actions.add(TouchAction(ActionType.POINTER_DOWN))
            actions.add(TouchAction(ActionType.PAUSE, millis = millis))
            actions.add(TouchAction(ActionType.POINTER_UP))
            return PointerActionFactory(actions)
        }
    }
}

/**
 * Performs a sequence of touch actions on the element [element].
 *
 * The touch actions are added by the block of the action through `addAction(pointer()...)`: a pause,
 * a press, a release or a movement of the pointer to a point of the screen.
 *
 * @param element the element to perform the touch actions on
 * @param function the block that configures the action before it runs
 */
fun performTouchAction(element: Element, function: (PerformTouchAction.() -> Unit)? = null): ActionData {
    return runAction(PerformTouchAction(element), function)
}

/**
 * Performs a sequence of touch actions on the element of the current page that is named
 * [elementName].
 *
 * The element is taken from the current page, so the step is broken when the page or the element
 * is not set.
 *
 * @param elementName the name of the element on the current page
 * @param function the block that configures the action before it runs
 */
@Deprecated("Use an Element class object instead of a string")
fun performTouchAction(elementName: String, function: (PerformTouchAction.() -> Unit)? = null): ActionData {
    val (element, result) = ActionHelper().getElement(elementName)
    if (element != null)
        return performTouchAction(element, function)
    val name = Localization.get("PerformTouchAction.DefaultName", elementName)
    val time = System.currentTimeMillis()
    return ActionData(result!!, HashMap(), name, time, time)
}
