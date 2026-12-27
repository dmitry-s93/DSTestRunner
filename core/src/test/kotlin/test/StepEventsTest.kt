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
import action.ActionStatus
import action.ScreenshotData
import config.MainConfig
import config.ScreenshotConfig
import org.json.JSONObject
import pazone.ashot.coordinates.Coords
import reporter.ErrorScreenshotArtifact
import reporter.ImageComparisonArtifact
import reporter.ReportReceiver
import reporter.StepFinishedEvent
import reporter.StepStartedEvent
import storage.ValueStorage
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
import kotlin.test.assertTrue

/**
 * Checks the events of the lifecycle of a step as [TestBuilder] emits them: the start and the
 * finish of the atomic and of the composite steps, the condition of the emission for the steps of
 * the hooks, the artifacts of a failed step and the finish of a step that fails in the comparison of
 * the screenshots, the isolation of a failure of a receiver.
 */
class StepEventsTest {
    private val tempDir: Path = Files.createTempDirectory("step-events-test")
    private val actualDir: Path = tempDir.resolve("actual")
    private val baselineDir: Path = tempDir.resolve("baseline")

    @AfterTest
    fun restoreState() {
        Thread.interrupted()
        ValueStorage.clear()
        if (Files.exists(tempDir))
            Files.walk(tempDir).sorted(Comparator.reverseOrder<Path>()).forEach { Files.delete(it) }
    }

    // --- Start and finish of the steps ---

    @Test
    fun atomicAndCompositeStepsEmitStartAndFinish() {
        val reporter = withReporters(RecordingReporter::class.java.name) {
            testBuilder("TEST_EVENTS") {
                steps {
                    step("01", passed("First"))
                    step("02", "Block") {
                        steps {
                            step("01", passed("Inside the block"))
                        }
                    }
                }
            }
            RecordingReporter.forTest("TEST_EVENTS")
        }

        assertEquals(
            listOf("TEST_EVENTS.01", "TEST_EVENTS.02.01", "TEST_EVENTS.02"),
            reporter.paths()
        )
        val atomicStart = assertNotNull(reporter.start("TEST_EVENTS.01"))
        assertEquals("First", atomicStart.name)
        assertEquals("TEST_EVENTS", atomicStart.parentId)
        assertEquals(false, atomicStart.isContainer)
        val blockStart = assertNotNull(reporter.start("TEST_EVENTS.02"))
        assertEquals("Block", blockStart.name)
        assertEquals(true, blockStart.isContainer)
        assertEquals(
            listOf(
                "start:TEST_EVENTS.01",
                "finish:TEST_EVENTS.01",
                "start:TEST_EVENTS.02",
                "start:TEST_EVENTS.02.01",
                "finish:TEST_EVENTS.02.01",
                "finish:TEST_EVENTS.02"
            ),
            reporter.events
        )
    }

    @Test
    fun startEventOfAnAtomicStepCarriesTheStartTimeOfTheAction() {
        val reporter = withReporters(RecordingReporter::class.java.name) {
            testBuilder("TEST_START_TIME") {
                steps {
                    step("01", ActionData(ActionResult(ActionStatus.PASSED), HashMap(), "Action", 1000L, 2000L))
                }
            }
            RecordingReporter.forTest("TEST_START_TIME")
        }

        val start = assertNotNull(reporter.start("TEST_START_TIME.01"))
        assertEquals(1000L, start.startTime)
        val finish = assertNotNull(reporter.step("TEST_START_TIME.01"))
        assertEquals(1000L, finish.startTime)
        assertEquals(2000L, finish.stopTime)
    }

    @Test
    fun finishEventOfAnAtomicStepCarriesTheParametersAndTheResultOfTheAction() {
        val reporter = withReporters(RecordingReporter::class.java.name) {
            testBuilder("TEST_FINISH") {
                steps {
                    step(
                        "01",
                        ActionData(
                            ActionResult(ActionStatus.FAILED, "boom", "trace line"),
                            hashMapOf("key" to "value"),
                            "Failing action",
                            1000L,
                            2000L
                        )
                    )
                }
            }
            RecordingReporter.forTest("TEST_FINISH")
        }

        val finish = assertNotNull(reporter.step("TEST_FINISH.01"))
        assertEquals("Failing action", finish.name)
        assertEquals(mapOf("key" to "value"), finish.parameters)
        assertEquals(ActionStatus.FAILED, finish.status)
        assertEquals("boom", finish.message)
        assertEquals("trace line", finish.trace)
        assertEquals(1000L, finish.startTime)
        assertEquals(2000L, finish.stopTime)
    }

    // --- Hooks ---

    @Test
    fun passingStepsOfHooksHaveNeitherStartNorFinish() {
        val reporter = withReporters(RecordingReporter::class.java.name) {
            testBuilder("TEST_HOOK_EVENTS") {
                before {
                    step("01_before", passed("Passing step of before"))
                }
                steps {
                    step("01", passed("Step of the test"))
                }
                after {
                    step("01_after", passed("Passing step of after"))
                }
            }
            RecordingReporter.forTest("TEST_HOOK_EVENTS")
        }

        assertEquals(listOf("TEST_HOOK_EVENTS.01"), reporter.paths())
        assertEquals(listOf("start:TEST_HOOK_EVENTS.01", "finish:TEST_HOOK_EVENTS.01"), reporter.events)
        assertNull(reporter.start("TEST_HOOK_EVENTS.01_before"), "A passing step of before has no start event")
        assertNull(reporter.start("TEST_HOOK_EVENTS.01_after"), "A passing step of after has no start event")
        assertNull(reporter.step("TEST_HOOK_EVENTS.01_before"))
        assertNull(reporter.step("TEST_HOOK_EVENTS.01_after"))
    }

    @Test
    fun failingStepsOfHooksHaveBothStartAndFinish() {
        val reporter = withReporters(RecordingReporter::class.java.name) {
            testBuilder("TEST_HOOK_FAILED_EVENTS") {
                before {
                    step("01_before", passed("Passing step of before"))
                    step("02_before", actionData(ActionStatus.FAILED, "Failing step of before"))
                }
                steps {
                    step("01", passed("Skipped step of the test"))
                }
                after {
                    step("01_after", "Failing block of after") {
                        optional()
                        throw IllegalStateException("error in the block of after")
                    }
                }
            }
            RecordingReporter.forTest("TEST_HOOK_FAILED_EVENTS")
        }

        assertEquals(
            listOf(
                "TEST_HOOK_FAILED_EVENTS.02_before",
                "TEST_HOOK_FAILED_EVENTS.01_after"
            ),
            reporter.paths()
        )
        assertEquals(
            listOf(
                "start:TEST_HOOK_FAILED_EVENTS.02_before",
                "finish:TEST_HOOK_FAILED_EVENTS.02_before",
                "start:TEST_HOOK_FAILED_EVENTS.01_after",
                "finish:TEST_HOOK_FAILED_EVENTS.01_after"
            ),
            reporter.events
        )
        assertEquals(
            true,
            assertNotNull(reporter.start("TEST_HOOK_FAILED_EVENTS.01_after")).isContainer
        )
    }

    // --- Artifacts ---

    @Test
    fun failingStepCarriesTheEncodedErrorScreenshot() {
        val reporter = withReporters(RecordingReporter::class.java.name) {
            testBuilder("TEST_ERROR_IMAGE") {
                steps {
                    step(
                        "01",
                        ActionData(
                            ActionResult(ActionStatus.FAILED, "boom", null, createImage()),
                            hashMapOf(),
                            "Failing step",
                            1000L,
                            2000L
                        )
                    )
                }
            }
            RecordingReporter.forTest("TEST_ERROR_IMAGE")
        }

        val step = assertNotNull(reporter.step("TEST_ERROR_IMAGE.01"))
        val screenshot = step.artifacts.filterIsInstance<ErrorScreenshotArtifact>().single()
        assertEquals(ScreenshotConfig.errorScreenshotFormat, screenshot.image.format)
        assertTrue(screenshot.image.bytes.isNotEmpty(), "The error screenshot must be encoded")
    }

    @Test
    fun comparisonStepCarriesTheComparisonDataAndTheNameWithoutTheSignInTheStart() {
        val reporter = withReporters(RecordingReporter::class.java.name) {
            testBuilder("TEST_COMPARISON") {
                steps {
                    step(
                        "01",
                        ActionData(
                            ActionResult(ActionStatus.PASSED),
                            hashMapOf("k" to "v"),
                            "Shot",
                            5000L,
                            6000L,
                            ScreenshotData(createImage(), emptySet(), emptySet())
                        )
                    )
                }
            }
            RecordingReporter.forTest("TEST_COMPARISON")
        }

        val start = assertNotNull(reporter.start("TEST_COMPARISON.01"))
        assertEquals("Shot", start.name, "The name of the start event must not carry the sign of the comparison")
        val finish = assertNotNull(reporter.step("TEST_COMPARISON.01"))
        assertEquals("Shot \uD83D\uDDBC", finish.name, "The finish event must name the comparison step")
        val comparison = finish.artifacts.filterIsInstance<ImageComparisonArtifact>().single()
        assertTrue(comparison.comparison.isComparisonStep)
        assertEquals(mapOf("k" to "v"), finish.parameters)
    }

    @Test
    fun comparisonStepCarriesThePathsOnlyAsComparisonData() {
        withScreenshotDirs(actualDir.toString(), baselineDir.toString()) {
            val reporter = withReporters(RecordingReporter::class.java.name) {
                testBuilder("TEST_PATHS") {
                    steps {
                        step(
                            "01",
                            ActionData(
                                ActionResult(ActionStatus.PASSED),
                                hashMapOf("k" to "v"),
                                "Shot",
                                5000L,
                                6000L,
                                ScreenshotData(createImage(), emptySet(), emptySet())
                            )
                        )
                    }
                }
                RecordingReporter.forTest("TEST_PATHS")
            }

            val finish = assertNotNull(reporter.step("TEST_PATHS.01"))
            val comparison = finish.artifacts.filterIsInstance<ImageComparisonArtifact>().single()
            assertNotNull(comparison.comparison.actualImagePath)
            assertNotNull(comparison.comparison.baselineImagePath)
            assertEquals(
                mapOf("k" to "v"),
                finish.parameters,
                "The paths of the comparison screenshots must not become parameters of the step"
            )
        }
    }

    @Test
    fun failedStepWithScreenshotIsNotCompared() {
        withScreenshotDirs(actualDir.toString(), baselineDir.toString()) {
            val reporter = withReporters(RecordingReporter::class.java.name) {
                testBuilder("TEST_FAILED_SHOT") {
                    steps {
                        step(
                            "01",
                            ActionData(
                                ActionResult(ActionStatus.FAILED, "boom"),
                                hashMapOf(),
                                "Shot",
                                5000L,
                                6000L,
                                ScreenshotData(createImage(), emptySet(), emptySet())
                            )
                        )
                    }
                }
                RecordingReporter.forTest("TEST_FAILED_SHOT")
            }

            val finish = assertNotNull(reporter.step("TEST_FAILED_SHOT.01"))
            assertEquals(ActionStatus.FAILED, finish.status)
            assertTrue(
                finish.artifacts.filterIsInstance<ImageComparisonArtifact>().isEmpty(),
                "A failed step must not be compared with its baseline"
            )
            assertEquals(
                "Shot",
                finish.name,
                "The name of a failed step must not carry the sign of the comparison"
            )
        }
    }

    @Test
    fun stepWithoutScreenshotIsNotCompared() {
        withScreenshotDirs(actualDir.toString(), baselineDir.toString()) {
            val reporter = withReporters(RecordingReporter::class.java.name) {
                testBuilder("TEST_WITHOUT_SHOT") {
                    steps {
                        step(
                            "01",
                            ActionData(
                                ActionResult(ActionStatus.PASSED),
                                hashMapOf(),
                                "Shot",
                                5000L,
                                6000L,
                                ScreenshotData(createImage(), emptySet(), emptySet())
                            )
                        )
                        step(
                            "02",
                            ActionData(
                                ActionResult(ActionStatus.PASSED),
                                hashMapOf(),
                                "No shot",
                                7000L,
                                8000L
                            )
                        )
                    }
                }
                RecordingReporter.forTest("TEST_WITHOUT_SHOT")
            }

            val withScreenshot = assertNotNull(reporter.step("TEST_WITHOUT_SHOT.01"))
            assertEquals(
                "Shot \uD83D\uDDBC",
                withScreenshot.name,
                "A passing step with a screenshot must be compared"
            )
            assertEquals(
                1,
                withScreenshot.artifacts.filterIsInstance<ImageComparisonArtifact>().size
            )
            val withoutScreenshot = assertNotNull(reporter.step("TEST_WITHOUT_SHOT.02"))
            assertEquals(ActionStatus.PASSED, withoutScreenshot.status)
            assertTrue(
                withoutScreenshot.artifacts.filterIsInstance<ImageComparisonArtifact>().isEmpty(),
                "A step without a screenshot must not be compared"
            )
            assertEquals("No shot", withoutScreenshot.name)
        }
    }

    // --- Finish of a step that fails ---

    @Test
    fun compositeStepThatThrowsEmitsTheFinishEvent() {
        val reporter = withReporters(RecordingReporter::class.java.name) {
            testBuilder("TEST_THROW") {
                steps {
                    step("01", "Block") {
                        optional()
                        throw IllegalStateException("error in the body of the step")
                    }
                }
            }
            RecordingReporter.forTest("TEST_THROW")
        }

        val step = assertNotNull(reporter.step("TEST_THROW.01"))
        assertEquals(ActionStatus.BROKEN, step.status)
        assertEquals(listOf("start:TEST_THROW.01", "finish:TEST_THROW.01"), reporter.events)
    }

    @Test
    fun errorOfTheComparisonLeavesTheStepWithTheFinishEvent() {
        withScreenshotDirs(actualDir.toString(), baselineDir.toString()) {
            val image = object : BufferedImage(12, 10, BufferedImage.TYPE_INT_RGB) {
                override fun getSubimage(x: Int, y: Int, w: Int, h: Int): BufferedImage {
                    throw AssertionError("the comparison failed")
                }
            }
            val reporter = withReporters(RecordingReporter::class.java.name) {
                assertFailsWith<AssertionError> {
                    testBuilder("TEST_COMPARISON_ERROR") {
                        steps {
                            step(
                                "01",
                                ActionData(
                                    ActionResult(ActionStatus.PASSED),
                                    hashMapOf(),
                                    "Shot",
                                    5000L,
                                    6000L,
                                    ScreenshotData(image, setOf(Coords(2, 2, 4, 4)), emptySet())
                                )
                            )
                        }
                    }
                }
                RecordingReporter.forTest("TEST_COMPARISON_ERROR")
            }

            assertEquals(
                listOf("start:TEST_COMPARISON_ERROR.01", "finish:TEST_COMPARISON_ERROR.01"),
                reporter.events,
                "An error of the comparison must leave the step with the finish event"
            )
        }
    }

    // --- Isolation of failures of a receiver ---

    @Test
    fun failingReceiverDoesNotStopTheTestAndOtherReceiversGetTheSteps() {
        val reporter = withReporters(
            FailingStepEventsReceiver::class.java.name,
            RecordingReporter::class.java.name
        ) {
            testBuilder("TEST_RECEIVER_FAIL") {
                steps {
                    step("01", passed("First"))
                    step("02", passed("Second"))
                }
            }
            RecordingReporter.forTest("TEST_RECEIVER_FAIL")
        }

        assertEquals(listOf("TEST_RECEIVER_FAIL.01", "TEST_RECEIVER_FAIL.02"), reporter.paths())
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_RECEIVER_FAIL.02")?.status)
    }

    @Test
    fun failingReceiverInSetTestInfoDoesNotStopTheTest() {
        val reporter = withReporters(
            FailingTestInfoReceiver::class.java.name,
            RecordingReporter::class.java.name
        ) {
            testBuilder("TEST_INFO_FAIL") {
                steps {
                    step("01", passed("First"))
                }
            }
            RecordingReporter.forTest("TEST_INFO_FAIL")
        }

        assertEquals(listOf("TEST_INFO_FAIL.01"), reporter.paths())
        assertEquals("Test TEST_INFO_FAIL", reporter.testName)
    }

    @Test
    fun failingReceiverOnStartDoesNotPreventTheFinish() {
        val reporter = withReporters(
            FailingStartReceiver::class.java.name,
            RecordingReporter::class.java.name
        ) {
            testBuilder("TEST_START_FAIL") {
                steps {
                    step("01", passed("First"))
                }
            }
            RecordingReporter.forTest("TEST_START_FAIL")
        }

        assertEquals(listOf("TEST_START_FAIL.01"), reporter.paths())
        assertEquals(
            listOf("start:TEST_START_FAIL.01", "finish:TEST_START_FAIL.01"),
            reporter.events
        )
    }

    // --- Support ---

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

    /** Runs [block] with the session that serves the receivers with the given class names. */
    private fun <T> withReporters(vararg classNames: String, block: () -> T): T {
        val reporters = MainConfig.reporterImpl
        val previous = reporters.toList()
        reporters.clear()
        reporters.addAll(classNames)
        try {
            return withReporterSession(block)
        } finally {
            reporters.clear()
            reporters.addAll(previous)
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

/** A receiver that fails on every event of a step. */
class FailingStepEventsReceiver : ReportReceiver {
    override fun setTestInfo(testId: String, testName: String) = Unit

    override fun stepStarted(event: StepStartedEvent) {
        throw IllegalStateException("the receiver fails on the start of a step")
    }

    override fun stepFinished(event: StepFinishedEvent) {
        throw IllegalStateException("the receiver fails on the finish of a step")
    }

    override fun quit() = Unit
}

/** A receiver that fails when it gets the info of the test. */
class FailingTestInfoReceiver : ReportReceiver {
    override fun setTestInfo(testId: String, testName: String) {
        throw IllegalStateException("the receiver fails in setTestInfo")
    }

    override fun stepFinished(event: StepFinishedEvent) = Unit

    override fun quit() = Unit
}

/** A receiver that fails on the start of a step only. */
class FailingStartReceiver : ReportReceiver {
    override fun setTestInfo(testId: String, testName: String) = Unit

    override fun stepStarted(event: StepStartedEvent) {
        throw IllegalStateException("the receiver fails on the start of a step")
    }

    override fun stepFinished(event: StepFinishedEvent) = Unit

    override fun quit() = Unit
}
