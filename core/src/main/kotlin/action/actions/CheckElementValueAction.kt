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
import org.awaitility.Awaitility
import org.awaitility.core.ConditionTimeoutException
import storage.ValueStorage
import test.page.Element
import java.time.Duration

class CheckElementValueAction(element: Element, expectedValue: String) : ElementAction(element) {
    private val expectedValue: String = ValueStorage.replace(expectedValue)
    private var elementValue: String? = null
    private var waitForExpectedValue: Boolean = false
    private var regexMode: Boolean = false
    var scrollToFindElement: Boolean? = null

    override fun getName(): String {
        return Localization.get("CheckElementValueAction.DefaultName", element.displayName)
    }

    override fun perform(): ActionResult {
        val locator = resolveLocator() ?: return brokeEmptyLocator()
        val driverSession = DriverSession.getSession()
        if (waitForExpectedValue) {
            try {
                Awaitility.await()
                    .atLeast(Duration.ofMillis(0))
                    .pollDelay(Duration.ofMillis(100))
                    .atMost(Duration.ofMillis(driverSession.getElementTimeout()))
                    .until {
                        elementValue = driverSession.getElementValue(locator, scrollToFindElement)
                        isValueMatch(elementValue!!, expectedValue)
                    }
            } catch (_: ConditionTimeoutException) {
                return fail(Localization.get("CheckElementValueAction.ElementValueNotMatch", elementValue, expectedValue))
            }
        } else {
            elementValue = driverSession.getElementValue(locator, scrollToFindElement)
            if (!isValueMatch(elementValue!!, expectedValue))
                return fail(Localization.get("CheckElementValueAction.ElementValueNotMatch", elementValue, expectedValue))
        }
        return pass()
    }

    private fun isValueMatch(currentValue: String, expectedValue: String): Boolean {
        if (regexMode)
            return currentValue.matches(Regex(expectedValue))
        return currentValue == expectedValue
    }

    override fun getParameters(): Map<String, Any> {
        return super.getParameters() + parameters {
            "elementValue" to elementValue
            if (expectedValue != elementValue)
                "expectedValue" to expectedValue
            "waitForExpectedValue" to waitForExpectedValue
            if (regexMode)
                "regexMode" to true
        }
    }

    /**
     * Wait for expected value
     */
    fun waitForExpectedValue() {
        waitForExpectedValue = true
    }

    /**
     * Check expected value as regular expression
     */
    fun regexMode() {
        regexMode = true
    }
}

/**
 * Checks that the value of the element [element] is equal to [expectedValue].
 *
 * Without the wait the value is read once and the step fails when it differs from the expected
 * one. With `waitForExpectedValue()` the value is read again until it matches or the timeout of
 * the driver expires. With `regexMode()` the value is compared with the expected one as a regular
 * expression.
 *
 * @param element the element whose value is checked
 * @param expectedValue the value that the element is expected to have; the placeholders of the test storage are substituted
 * @param function the block that configures the action before it runs
 */
fun checkElementValue(
    element: Element,
    expectedValue: String,
    function: (CheckElementValueAction.() -> Unit)? = null
): ActionData {
    return runAction(CheckElementValueAction(element, expectedValue), function)
}

/**
 * Checks that the value of the element of the current page that is named [elementName] is equal to
 * [expectedValue].
 *
 * The element is taken from the current page, so the step is broken when the page or the element
 * is not set.
 *
 * @param elementName the name of the element on the current page
 * @param expectedValue the value that the element is expected to have; the placeholders of the test storage are substituted
 * @param function the block that configures the action before it runs
 */
@Deprecated("Use an Element class object instead of a string")
fun checkElementValue(
    elementName: String,
    expectedValue: String,
    function: (CheckElementValueAction.() -> Unit)? = null
): ActionData {
    val (element, result) = ActionHelper().getElement(elementName)
    if (element != null)
        return checkElementValue(element, expectedValue, function)
    val name = Localization.get("CheckElementValueAction.DefaultName", elementName)
    val time = System.currentTimeMillis()
    return ActionData(result!!, HashMap(), name, time, time)
}
