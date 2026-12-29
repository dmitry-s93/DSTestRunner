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

package test

import action.ActionData
import action.ActionResult
import action.ActionReturn
import action.ActionStatus
import action.ScreenshotData
import action.actions.checkLoadPage
import action.actions.click
import config.Localization
import config.ScreenshotConfig
import org.json.JSONObject
import pazone.ashot.coordinates.Coords
import storage.PageStorage
import storage.ValueStorage
import test.element.Locator
import test.element.LocatorType
import test.page.Element
import test.page.Page
import test.page.PageData
import java.awt.Color
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * Checks how the name of a step is chosen: the default name of the action, the name set in the block
 * of the action, the name passed to `step(...)`, their priority, the empty value, the sign of the
 * comparison of the screenshots and the isolation of the name between the steps.
 */
class StepNamingTest {
    private val tempDir: Path = Files.createTempDirectory("step-naming-test")
    private val actualDir: Path = tempDir.resolve("actual")
    private val baselineDir: Path = tempDir.resolve("baseline")

    @AfterTest
    fun restoreState() {
        Thread.interrupted()
        ValueStorage.clear()
        if (Files.exists(tempDir))
            Files.walk(tempDir).sorted(Comparator.reverseOrder<Path>()).forEach { Files.delete(it) }
    }

    // --- Default name and the block of the action ---

    @Test
    fun defaultNameOfTheActionIsUsedWhenNoNameIsSet() {
        val reporter = withReporter {
            testBuilder("TEST_DEFAULT_NAME") {
                steps {
                    step("01", click(element))
                }
            }
            RecordingReporter.forTest("TEST_DEFAULT_NAME")
        }

        val step = assertNotNull(reporter.step("TEST_DEFAULT_NAME.01"))
        assertEquals(Localization.get("ClickAction.DefaultName", element.displayName), step.name)
    }

    @Test
    fun actionResolvesItsNameFromItsBlock() {
        val defaultName = Localization.get("ClickAction.DefaultName", element.displayName)
        lateinit var named: ActionData
        lateinit var plain: ActionData
        withReporter {
            testBuilder("TEST_RESOLVE_NAME") {
                steps {
                    named = click(element) { name = "Custom name" }
                    plain = click(element)
                    step("01", named)
                }
            }
        }

        assertEquals("Custom name", named.actionName)
        assertEquals(defaultName, plain.actionName)
    }

    @Test
    fun nameFromTheBlockOfTheActionIsTheNameOfTheStep() {
        val reporter = withReporter {
            testBuilder("TEST_BLOCK_NAME") {
                steps {
                    step("01", click(element) { name = "Custom name" })
                }
            }
            RecordingReporter.forTest("TEST_BLOCK_NAME")
        }

        assertEquals("Custom name", assertNotNull(reporter.step("TEST_BLOCK_NAME.01")).name)
    }

    @Test
    fun nameInTheBlockWorksTogetherWithOptional() {
        val reporter = withReporter {
            testBuilder("TEST_OPTIONAL_NAME") {
                steps {
                    step("01", click(element) { optional(); name = "Custom name" })
                    step("02", passed("Next step"))
                }
            }
            RecordingReporter.forTest("TEST_OPTIONAL_NAME")
        }

        assertEquals("Custom name", assertNotNull(reporter.step("TEST_OPTIONAL_NAME.01")).name)
        assertEquals("Next step", assertNotNull(reporter.step("TEST_OPTIONAL_NAME.02")).name)
    }

    @Test
    fun nameInTheTakeScreenshotBlockIsTheNameOfTheStep() {
        val reporter = withCurrentPageRestored {
            withReporter {
                testBuilder("TEST_SHOT_BLOCK_NAME") {
                    steps {
                        step("01", checkLoadPage(page) {
                            takeScreenshot {
                                name = "Custom name"
                            }
                        })
                    }
                }
                RecordingReporter.forTest("TEST_SHOT_BLOCK_NAME")
            }
        }

        assertEquals("Custom name", assertNotNull(reporter.step("TEST_SHOT_BLOCK_NAME.01")).name)
    }

    // --- Name passed to step(...) ---

    @Test
    fun nameOfTheStepParameterIsTheNameOfTheStep() {
        val reporter = withReporter {
            testBuilder("TEST_PARAM_NAME") {
                steps {
                    step("01", click(element), name = "From the step")
                }
            }
            RecordingReporter.forTest("TEST_PARAM_NAME")
        }

        assertEquals("From the step", assertNotNull(reporter.step("TEST_PARAM_NAME.01")).name)
    }

    @Test
    fun nameOfTheStepParameterWinsOverTheNameOfTheAction() {
        val reporter = withReporter {
            testBuilder("TEST_PARAM_PRIORITY") {
                steps {
                    step("01", click(element) { name = "From the block" }, name = "From the step")
                }
            }
            RecordingReporter.forTest("TEST_PARAM_PRIORITY")
        }

        assertEquals("From the step", assertNotNull(reporter.step("TEST_PARAM_PRIORITY.01")).name)
    }

    @Test
    fun emptyNameLeavesTheDefaultNameOfTheAction() {
        val defaultName = Localization.get("ClickAction.DefaultName", element.displayName)
        val reporter = withReporter {
            testBuilder("TEST_EMPTY_NAME") {
                steps {
                    step("01", click(element) { name = ""; optional() })
                    step("02", click(element), name = "")
                }
            }
            RecordingReporter.forTest("TEST_EMPTY_NAME")
        }

        assertEquals(defaultName, assertNotNull(reporter.step("TEST_EMPTY_NAME.01")).name)
        assertEquals(defaultName, assertNotNull(reporter.step("TEST_EMPTY_NAME.02")).name)
    }

    @Test
    fun nameOfTheStepIsKeptAsItIsWritten() {
        val reporter = withReporter {
            testBuilder("TEST_PADDED_NAME") {
                steps {
                    step("01", click(element), name = "  Padded name  ")
                }
            }
            RecordingReporter.forTest("TEST_PADDED_NAME")
        }

        assertEquals("  Padded name  ", assertNotNull(reporter.step("TEST_PADDED_NAME.01")).name)
    }

    @Test
    fun compositeStepKeepsTheNameOfItsArgument() {
        val reporter = withReporter {
            testBuilder("TEST_COMPOSITE_NAME") {
                steps {
                    step("01", "Block") {
                        steps {
                            step("01", passed("Inside the block"))
                        }
                    }
                }
            }
            RecordingReporter.forTest("TEST_COMPOSITE_NAME")
        }

        assertEquals("Block", assertNotNull(reporter.step("TEST_COMPOSITE_NAME.01")).name)
        assertEquals("Inside the block", assertNotNull(reporter.step("TEST_COMPOSITE_NAME.01.01")).name)
    }

    // --- Isolation of the name between the steps ---

    @Test
    fun stepsOfACompositeStepGetTheirOwnNames() {
        val reporter = withReporter {
            testBuilder("TEST_TWO_NAMES") {
                steps {
                    step("01", "Block") {
                        steps {
                            step("01", click(element) { name = "First name"; optional() })
                            step("02", click(element) { name = "Second name"; optional() })
                        }
                    }
                }
            }
            RecordingReporter.forTest("TEST_TWO_NAMES")
        }

        assertEquals("First name", assertNotNull(reporter.step("TEST_TWO_NAMES.01.01")).name)
        assertEquals("Second name", assertNotNull(reporter.step("TEST_TWO_NAMES.01.02")).name)
    }

    @Test
    fun nameOfTheStepIsNotHandedToTheNextStepWhenTheActionFails() {
        val reporter = withReporter {
            testBuilder("TEST_ACTION_ERROR") {
                steps {
                    assertFailsWith<NotImplementedError> {
                        step("01", throwingAction { name = "Custom name" })
                    }
                    step("02", passed("Own name"))
                }
            }
            RecordingReporter.forTest("TEST_ACTION_ERROR")
        }

        assertNull(reporter.step("TEST_ACTION_ERROR.01"))
        assertEquals("Own name", assertNotNull(reporter.step("TEST_ACTION_ERROR.02")).name)
    }

    @Test
    fun nameOfTheStepIsNotHandedToTheNextStepWhenTheComparisonFails() {
        withScreenshotDirs(actualDir.toString(), baselineDir.toString()) {
            val image = object : BufferedImage(12, 10, BufferedImage.TYPE_INT_RGB) {
                override fun getSubimage(x: Int, y: Int, w: Int, h: Int): BufferedImage {
                    throw AssertionError("the comparison failed")
                }
            }
            val reporter = withReporter {
                testBuilder("TEST_COMPARISON_ERROR_NAME") {
                    steps {
                        assertFailsWith<AssertionError> {
                            step("01", screenshotAction(image) { name = "Custom name" })
                        }
                        step("02", passed("Own name"))
                    }
                }
                RecordingReporter.forTest("TEST_COMPARISON_ERROR_NAME")
            }

            assertEquals(
                "Own name",
                assertNotNull(reporter.step("TEST_COMPARISON_ERROR_NAME.02")).name
            )
        }
    }

    // --- The sign of the comparison of the screenshots ---

    @Test
    fun comparisonStepAddsTheSignAfterTheChoiceOfTheName() {
        withScreenshotDirs(actualDir.toString(), baselineDir.toString()) {
            lateinit var reporter: RecordingReporter
            val output = captureOutput {
                reporter = withReporter {
                    testBuilder("TEST_SIGN_NAME") {
                        steps {
                            step("01", screenshotAction(createImage()) { name = "Custom name" })
                        }
                    }
                    RecordingReporter.forTest("TEST_SIGN_NAME")
                }
            }

            val start = assertNotNull(reporter.start("TEST_SIGN_NAME.01"))
            assertEquals("Custom name", start.name)
            val finish = assertNotNull(reporter.step("TEST_SIGN_NAME.01"))
            assertEquals("Custom name \uD83D\uDDBC", finish.name)
            assertTrue(
                output.contains("Custom name \uD83D\uDDBC"),
                "The log of the step must carry the name with the sign: $output"
            )
        }
    }

    // --- The data of the step is not changed ---

    @Test
    fun actionDataIsNotChangedByTheStep() {
        val data = passed("Original name")
        val result = data.actionResult
        val parameters = HashMap(data.actionParameters)
        val name = data.actionName
        val startTime = data.startTime
        val stopTime = data.stopTime

        withReporter {
            testBuilder("TEST_ACTION_DATA") {
                steps {
                    step("01", data, name = "Custom name")
                }
            }
        }

        assertSame(result, data.actionResult)
        assertSame(result, data.getResult())
        assertEquals(parameters, data.actionParameters)
        assertEquals(name, data.actionName)
        assertEquals(startTime, data.startTime)
        assertEquals(stopTime, data.stopTime)
        assertNull(data.screenshot)
    }

    // --- Support ---

    private val element = Element(Locator("//button[@id='login']", LocatorType.XPATH), "Login button")

    private val page = Page(PageData("Login page"))

    private fun createImage(): BufferedImage {
        val image = BufferedImage(12, 10, BufferedImage.TYPE_INT_RGB)
        val graphics = image.createGraphics()
        try {
            graphics.color = Color.WHITE
            graphics.fillRect(0, 0, image.width, image.height)
        } finally {
            graphics.dispose()
        }
        return image
    }

    /**
     * Builds the data of a passing step with a screenshot: the block of the stand-in action sets the
     * name of the step, the screenshot is attached to the data afterwards.
     */
    private fun screenshotAction(
        image: BufferedImage,
        function: (TestActionConfig.() -> Unit)? = null
    ): ActionData {
        val data = testAction(ActionStatus.PASSED, "Shot", function)
        val screenshot = ScreenshotData(image, setOf(Coords(2, 2, 4, 4)), emptySet())
        return ActionData(data.actionResult, data.actionParameters, data.actionName, 5000L, 6000L, screenshot)
    }

    /**
     * Runs [block] with the current page of [PageStorage] restored afterwards: an action that sets
     * the current page keeps it in a thread local, so the test puts the previous value back.
     */
    private fun <T> withCurrentPageRestored(block: () -> T): T {
        val field = PageStorage::class.java.getDeclaredField("currentPage")
        field.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val currentPage = field.get(null) as ThreadLocal<Any?>
        val previous = currentPage.get()
        try {
            return block()
        } finally {
            if (previous == null)
                currentPage.remove()
            else
                currentPage.set(previous)
        }
    }

    /**
     * Runs [block] with the directories of the screenshots set to the given ones, and returns the
     * configuration of the screenshots to its previous state afterwards.
     */
    private fun <T> withScreenshotDirs(actual: String, baseline: String, block: () -> T): T {
        val previous = screenshotConfigSnapshot()
        ScreenshotConfig.load(
            JSONObject()
                .put(
                    "Screenshot",
                    JSONObject()
                        .put("actualScreenshotDir", actual)
                        .put("baselineScreenshotDir", baseline)
                        .put("saveBaselineIfMissing", true)
                )
        )
        try {
            return block()
        } finally {
            ScreenshotConfig.load(JSONObject().put("Screenshot", previous))
        }
    }

    private fun screenshotConfigSnapshot(): JSONObject {
        val snapshot = JSONObject()
            .put("takeScreenshotOnError", ScreenshotConfig.takeScreenshotOnError)
            .put("saveBaselineIfMissing", ScreenshotConfig.saveBaselineIfMissing)
            .put("allowableDifference", ScreenshotConfig.allowableDifference)
            .put("baselineScreenshotDir", ScreenshotConfig.baselineScreenshotDir)
            .put("actualScreenshotDir", ScreenshotConfig.actualScreenshotDir)
            .put("waitTimeBeforeScreenshot", ScreenshotConfig.waitTimeBeforeScreenshot)
            .put("expandIgnoredAreasByPixels", ScreenshotConfig.expandIgnoredAreasByPixels)
            .put("errorScreenshotFormat", ScreenshotConfig.errorScreenshotFormat.name)
            .put("errorScreenshotQuality", ScreenshotConfig.errorScreenshotQuality)
        ScreenshotConfig.executeJavaScriptBeforeScreenshot?.let { snapshot.put("executeJavaScriptBeforeScreenshot", it) }
        ScreenshotConfig.executeJavaScriptAfterScreenshot?.let { snapshot.put("executeJavaScriptAfterScreenshot", it) }
        return snapshot
    }
}

/**
 * A stand-in action whose execution throws a critical error, as a driver method that is not
 * implemented does: the error leaves the block of the action before the data of the step is built.
 */
private class ThrowingAction : ActionReturn() {
    fun getName(): String = "Default name"

    fun execute(): ActionResult = throw NotImplementedError("The method is not implemented")
}

/** Builds the data of a step of an action that throws before the step is executed. */
private fun throwingAction(function: (ThrowingAction.() -> Unit)? = null): ActionData {
    val action = ThrowingAction()
    function?.invoke(action)
    val startTime = System.currentTimeMillis()
    val result = action.execute()
    return ActionData(result, HashMap(), action.getName(), startTime, System.currentTimeMillis())
}
