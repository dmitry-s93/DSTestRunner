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
import storage.ValueStorage
import test.page.Element

class SetFieldValueAction(element: Element, value: String) : ElementAction(element) {
    private val value: String = ValueStorage.replace(value)
    private var sequenceMode: Boolean = false
    @Suppress("MemberVisibilityCanBePrivate")
    var hideKeyboard: Boolean = true

    override fun getName(): String {
        return Localization.get("SetFieldValueAction.DefaultName", value, element.displayName)
    }

    override fun perform(): ActionResult {
        val locator = resolveLocator() ?: return brokeEmptyLocator()
        DriverSession.getSession().setValue(locator, value, sequenceMode, hideKeyboard)
        return pass()
    }

    override fun getParameters(): Map<String, Any> {
        return super.getParameters() + parameters {
            "value" to value
            "sequenceMode" to sequenceMode
        }
    }

    fun sequenceMode() {
        sequenceMode = true
    }
}

/**
 * Enters the [value] into the field [element].
 *
 * @param element the field to enter the value into
 * @param value the value to enter; the placeholders of the test storage are substituted
 * @param function the block that configures the action before it runs
 */
fun setFieldValue(element: Element, value: String, function: (SetFieldValueAction.() -> Unit)? = null): ActionData {
    return runAction(SetFieldValueAction(element, value), function)
}

/**
 * Enters the [value] into the field of the current page that is named [elementName].
 *
 * The element is taken from the current page, so the step is broken when the page or the element
 * is not set.
 *
 * @param elementName the name of the field on the current page
 * @param value the value to enter; the placeholders of the test storage are substituted
 * @param function the block that configures the action before it runs
 */
@Deprecated("Use an Element class object instead of a string")
fun setFieldValue(elementName: String, value: String, function: (SetFieldValueAction.() -> Unit)? = null): ActionData {
    val (element, result) = ActionHelper().getElement(elementName)
    if (element != null)
        return setFieldValue(element, value, function)
    val name = Localization.get("SetFieldValueAction.DefaultName", value, elementName)
    val time = System.currentTimeMillis()
    return ActionData(result!!, HashMap(), name, time, time)
}
