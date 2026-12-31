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

import java.awt.Color
import java.awt.image.BufferedImage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Checks the function that runs an action and builds the data of its step: the name of the block of
 * the action wins over the default name of the action, the times of the step are measured and the
 * screenshot is taken through [HasScreenshot] only.
 */
class RunActionTest {

    @Test
    fun customNameWinsOverTheDefaultName() {
        val data = runAction(NamedAction()) { customName = "Custom name" }

        assertEquals("Custom name", data.actionName)
    }

    @Test
    fun emptyCustomNameLeavesTheDefaultName() {
        val data = runAction(NamedAction())

        assertEquals("Default name of the action", data.actionName)
    }

    @Test
    fun emptyCustomNameSetByTheBlockLeavesTheDefaultName() {
        val data = runAction(NamedAction()) { customName = "" }

        assertEquals("Default name of the action", data.actionName)
    }

    @Test
    fun timesOfTheStepAreMeasured() {
        val before = System.currentTimeMillis()
        val data = runAction(NamedAction())
        val after = System.currentTimeMillis()

        assertTrue(data.startTime <= data.stopTime, "The start must not be later than the stop")
        assertTrue(data.startTime >= before, "The start must be taken when the action runs")
        assertTrue(data.stopTime <= after, "The stop must be taken when the action runs")
    }

    @Test
    fun blockOfTheActionRunsBeforeTheAction() {
        val action = NamedAction()

        val data = runAction(action) { flag = true }

        assertTrue(action.flag, "The block of the action must be applied")
        assertEquals(ActionStatus.PASSED, data.actionResult.getStatus())
        assertEquals(true, data.actionParameters["flag"])
    }

    @Test
    fun screenshotIsTakenThroughHasScreenshot() {
        val image = createImage()
        val action = ScreenshotAction(image)

        val data = runAction(action)

        val screenshot = assertNotNull(data.screenshot)
        assertTrue(screenshot === action.shot, "The screenshot must be the one of the action")
        assertEquals(image, screenshot.image)
    }

    @Test
    fun actionWithoutHasScreenshotLeavesTheScreenshotEmpty() {
        val data = runAction(NamedAction())

        assertNull(data.screenshot)
    }

    @Test
    fun exceptionOfTheActionIsReportedWithTheDataOfTheStep() {
        val data = runAction(ThrowingAction())

        assertEquals(ActionStatus.BROKEN, data.actionResult.getStatus())
        assertNotNull(data.actionResult.getTrace())
        assertNull(data.screenshot)
    }

    private fun createImage(): BufferedImage {
        val image = BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB)
        val graphics = image.createGraphics()
        try {
            graphics.color = Color.WHITE
            graphics.fillRect(0, 0, image.width, image.height)
        } finally {
            graphics.dispose()
        }
        return image
    }

    private class NamedAction : BaseAction() {
        var flag: Boolean = false

        override fun getName(): String = "Default name of the action"

        override fun perform(): ActionResult = pass()

        override fun getParameters(): Map<String, Any> = parameters {
            "flag" to flag
        }
    }

    private class ScreenshotAction(private val image: BufferedImage) : BaseAction(), HasScreenshot {
        val shot: ScreenshotData = ScreenshotData(image, emptySet(), emptySet())

        override fun getName(): String = "Screenshot action"

        override fun perform(): ActionResult = pass()

        override fun getScreenshot(): ScreenshotData = shot
    }

    private class ThrowingAction : BaseAction() {
        override fun getName(): String = "Throwing action"

        override fun getErrorKey(): String = "WaitTimeAction.GeneralError"

        override fun perform(): ActionResult {
            throw IllegalStateException("driver failed")
        }
    }
}
