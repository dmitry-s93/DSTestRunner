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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Checks the base class of the actions: an exception of the action becomes a broken result with the
 * message of the action and the trace, an action reports the key of its message itself and the
 * explicit results of the action are kept.
 */
class BaseActionTest {

    @Test
    fun exceptionOfTheActionBecomesABrokenResult() {
        val action = ThrowingAction()

        val result = action.execute()

        assertEquals(ActionStatus.BROKEN, result.getStatus())
        assertEquals(Localization.get("WaitTimeAction.GeneralError", "driver failed"), result.getMessage())
        assertNotNull(result.getTrace())
        assertTrue(
            result.getTrace()!!.contains("IllegalStateException"),
            "The trace must be kept: ${result.getTrace()}"
        )
    }

    @Test
    fun errorKeyIsBuiltFromTheNameOfTheClass() {
        assertEquals("ActionWithoutOwnKey.GeneralError", ActionWithoutOwnKey().getErrorKey())
    }

    @Test
    fun actionReportsItsOwnErrorKey() {
        val action = ForeignErrorKeyAction()

        val result = action.execute()

        assertEquals("ClickAction.GeneralError", action.getErrorKey())
        assertEquals(Localization.get("ClickAction.GeneralError", "other failure"), result.getMessage())
        assertEquals(ActionStatus.BROKEN, result.getStatus())
    }

    @Test
    fun explicitResultsOfTheActionAreKept() {
        assertEquals(ActionStatus.PASSED, PassingAction().execute().getStatus())
        val failed = FailingAction().execute()
        assertEquals(ActionStatus.FAILED, failed.getStatus())
        assertEquals("The value does not match", failed.getMessage())
        val broken = EmptyLocatorAction().execute()
        assertEquals(ActionStatus.BROKEN, broken.getStatus())
        assertEquals(
            Localization.get("General.ElementLocatorNotSpecified"),
            broken.getMessage()
        )
    }

    @Test
    fun actionWithoutParametersReturnsAnEmptyMap() {
        assertTrue(PassingAction().getParameters().isEmpty())
    }

    @Test
    fun customNameIsKeptByTheAction() {
        val action = PassingAction()
        action.customName = "Custom name"

        assertEquals("Custom name", action.customName)
    }

    private class ThrowingAction : BaseAction() {
        override fun getName(): String = "Throwing action"

        override fun getErrorKey(): String = "WaitTimeAction.GeneralError"

        override fun perform(): ActionResult {
            throw IllegalStateException("driver failed")
        }
    }

    private class ActionWithoutOwnKey : BaseAction() {
        override fun getName(): String = "Action without own key"

        override fun perform(): ActionResult = pass()
    }

    private class ForeignErrorKeyAction : BaseAction() {
        override fun getName(): String = "Foreign action"

        override fun getErrorKey(): String = "ClickAction.GeneralError"

        override fun perform(): ActionResult {
            throw IllegalStateException("other failure")
        }
    }

    private class PassingAction : BaseAction() {
        override fun getName(): String = "Passing action"

        override fun perform(): ActionResult = pass()
    }

    private class FailingAction : BaseAction() {
        override fun getName(): String = "Failing action"

        override fun perform(): ActionResult = fail("The value does not match")
    }

    private class EmptyLocatorAction : BaseAction() {
        override fun getName(): String = "Empty locator action"

        override fun perform(): ActionResult = broke(Localization.get("General.ElementLocatorNotSpecified"))
    }
}
