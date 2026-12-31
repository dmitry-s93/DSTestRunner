/* Copyright 2026 DSTestRunner Contributors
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

package action

import config.Localization
import storage.ValueStorage
import test.element.Locator
import test.element.LocatorType
import test.page.Element
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Checks the base class of the actions that work with an element: the parameters of the element,
 * the resolution of the locator with the arguments of the locator and the broken result of an
 * element whose locator is empty.
 */
class ElementActionTest {
    private val element = Element(
        Locator("//button[@data-id='login']", LocatorType.XPATH),
        "Login button"
    )
    private val parameterizedElement = Element(
        Locator("//button[@data-id='%s']", LocatorType.XPATH),
        "Parameterized button"
    )

    @AfterTest
    fun clearStorage() {
        ValueStorage.clear()
    }

    @Test
    fun parametersContainTheNameAndTheLocatorOfTheElement() {
        val action = ResolvingElementAction(element)

        action.execute()

        val parameters = action.getParameters()
        assertEquals("Login button", parameters["elementName"])
        assertEquals("//button[@data-id='login']", parameters["elementLocator"])
    }

    @Test
    fun locatorArgumentSubstitutesTheValueIntoTheLocator() {
        val action = ResolvingElementAction(parameterizedElement)
        action.locatorArgument("first")

        val result = action.execute()

        assertEquals(ActionStatus.PASSED, result.getStatus())
        assertEquals("//button[@data-id='first']", action.getParameters()["elementLocator"])
    }

    @Test
    fun locatorArgumentSubstitutesThePlaceholderOfTheStorage() {
        ValueStorage.setValue("userId", "42")
        val action = ResolvingElementAction(parameterizedElement)

        action.locatorArgument("{userId}")
        action.execute()

        assertEquals("//button[@data-id='42']", action.getParameters()["elementLocator"])
    }

    @Test
    fun emptyLocatorLeavesTheStepBroken() {
        val action = ResolvingElementAction(Element(Locator("", LocatorType.XPATH), "Empty element"))

        val result = action.execute()

        assertEquals(ActionStatus.BROKEN, result.getStatus())
        assertEquals(Localization.get("General.ElementLocatorNotSpecified"), result.getMessage())
        assertEquals("Empty element", action.getParameters()["elementName"])
        assertEquals("", action.getParameters()["elementLocator"])
    }

    @Test
    fun actionThatResolvesNoLocatorReceivesNull() {
        val action = ResolvingElementAction(Element(Locator("", LocatorType.XPATH), "Empty element"))

        action.execute()

        assertNull(action.resolvedLocator)
    }

    @Test
    fun locatorIsResolvedWithTheLocatorOfTheElement() {
        val action = ResolvingElementAction(element)

        action.execute()

        val locator = assertNotNull(action.resolvedLocator)
        assertEquals("//button[@data-id='login']", locator.value)
        assertEquals(LocatorType.XPATH, locator.type)
    }

    @Test
    fun elementActionAddsTheParametersOfItsOwn() {
        val action = ResolvingElementAction(element)
        action.execute()

        val parameters = action.getParameters()
        assertEquals(setOf("elementName", "elementLocator", "resolved"), parameters.keys)
        assertEquals(true, parameters["resolved"])
    }

    @Test
    fun exceptionOfTheActionBecomesABrokenResult() {
        val action = ResolvingElementAction(parameterizedElement)

        val result = action.execute()

        assertEquals(ActionStatus.BROKEN, result.getStatus())
        assertTrue(
            result.getMessage()!!.startsWith(Localization.get("WaitTimeAction.GeneralError", "").trim()),
            "The message must be the message of the action: ${result.getMessage()}"
        )
        assertNotNull(result.getTrace())
    }

    private class ResolvingElementAction(element: Element) : ElementAction(element) {
        var resolvedLocator: Locator? = null

        override fun getName(): String = "Resolving action"

        override fun getErrorKey(): String = "WaitTimeAction.GeneralError"

        override fun perform(): ActionResult {
            resolvedLocator = resolveLocator() ?: return brokeEmptyLocator()
            return pass()
        }

        override fun getParameters(): Map<String, Any> {
            return super.getParameters() + parameters {
                "resolved" to (resolvedLocator != null)
            }
        }
    }
}
