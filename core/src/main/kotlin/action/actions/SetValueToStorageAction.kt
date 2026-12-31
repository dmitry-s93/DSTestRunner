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
import action.ElementAction
import action.helper.ActionHelper
import action.parameters
import action.runAction
import config.Localization
import driver.DriverSession
import storage.ValueStorage
import test.element.Locator
import test.page.Element

class SetValueToStorageAction(
    private val name: String,
    private var value: String?,
    private val element: Element?,
    private val attributeName: String?
) : BaseAction() {
    private var elementLocator: Locator? = null
    private val locatorArguments = ArrayList<String>()

    override fun getName(): String {
        return Localization.get("SetValueToStorageAction.DefaultName", value, name)
    }

    override fun perform(): ActionResult {
        if (name.isEmpty())
            return broke(Localization.get("SetValueToStorageAction.NameCanNotBeEmpty"))
        if (value == null && element == null)
            return broke(Localization.get("SetValueToStorageAction.RequiredParameterNotSpecified"))
        if (value != null)
            value = ValueStorage.replace(value!!)
        if (element != null) {
            elementLocator = element.locator.withReplaceArgs(*locatorArguments.toArray())
            if (elementLocator!!.value.isEmpty())
                return broke(Localization.get(ElementAction.EMPTY_LOCATOR_KEY))
            value = DriverSession.getSession().getElementValue(elementLocator!!, attributeName = attributeName)
        }
        ValueStorage.setValue(name, value!!)
        return pass()
    }

    override fun getParameters(): Map<String, Any> {
        return parameters {
            "name" to name
            "value" to value
            "elementName" to element
            "elementLocator" to elementLocator
            "attributeName" to attributeName
        }
    }

    /**
     * Substitutes the argument into the element locator
     */
    fun locatorArgument(value: String) {
        locatorArguments.add(ValueStorage.replace(value))
    }
}

/**
 * Adds the value in the test storage
 *
 * Requires [value] or [elementName]
 *
 * @param name the name of the variable of the test storage
 * @param value the value to save; the placeholders of the test storage are substituted
 * @param elementName the name of the element of the current page whose value is saved instead of [value]
 * @param attributeName the name of the attribute of the element whose value is saved
 * @param function the block that configures the action before it runs
 */
fun setValueToStorage(name: String, value: String? = null, elementName: String? = null, attributeName: String? = null, function: (SetValueToStorageAction.() -> Unit)? = null): ActionData {
    if (elementName != null) {
        val (element, result) = ActionHelper().getElement(elementName)
        if (element != null)
            return setValueToStorage(name, element, attributeName, function)
        val actionName = Localization.get("SetValueToStorageAction.DefaultName", value, name)
        val time = System.currentTimeMillis()
        return ActionData(result!!, HashMap(), actionName, time, time)
    }
    return runAction(SetValueToStorageAction(name, value, null, attributeName), function)
}

/**
 * Adds the value in the test storage
 *
 * Requires [element]
 *
 * @param name the name of the variable of the test storage
 * @param element the element whose value is saved in the test storage
 * @param attributeName the name of the attribute of the element whose value is saved
 * @param function the block that configures the action before it runs
 */
fun setValueToStorage(name: String, element: Element, attributeName: String? = null, function: (SetValueToStorageAction.() -> Unit)? = null): ActionData {
    return runAction(SetValueToStorageAction(name, null, element, attributeName), function)
}
