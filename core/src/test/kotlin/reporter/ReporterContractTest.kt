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

package reporter

import action.ActionResult
import action.ActionStatus
import action.ImageComparisonData
import config.MainConfig
import config.ScreenshotConfig
import logger.LogLevel
import logger.Logger
import utils.ImageFormat
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Checks the contract of the events of a step and the isolation of the failures of the receivers:
 * the events of the start and the finish, the artifacts, the immutability of the parameters, the
 * single place of the encoding of the error screenshot, the logging of a failure of a receiver, the
 * single set of the caught errors and the session of the receivers that has not been created.
 *
 * The receivers are created by [ReporterFactory] from the class names, as the real ones are, so the
 * instances the session created are taken from the static registries of the test receivers.
 */
class ReporterContractTest {
    private val previousReporters: List<String> = MainConfig.reporterImpl.toList()
    private val previousLevel: LogLevel = Logger.level
    private val previousFormat: ImageFormat = ScreenshotConfig.errorScreenshotFormat
    private val previousQuality: Int = ScreenshotConfig.errorScreenshotQuality

    @AfterTest
    fun restoreState() {
        Thread.interrupted()
        Logger.level = previousLevel
        MainConfig.reporterImpl.clear()
        MainConfig.reporterImpl.addAll(previousReporters)
        ReporterSession.closeSession()
        Recorded.clear()
        assertEquals(previousFormat, ScreenshotConfig.errorScreenshotFormat)
        assertEquals(previousQuality, ScreenshotConfig.errorScreenshotQuality)
    }

    // --- Events of a step ---

    @Test
    fun startAndFinishAreDeliveredInOrder() {
        val events = withReceivers(RecordingReceiver::class.java.name) {
            ReportEmitter.setTestInfo("TEST_EVENTS", "Test")
            ReportEmitter.stepStarted("01", "TEST_EVENTS", "Step", 1000L, isContainer = false)
            ReportEmitter.stepFinished(
                "01",
                "TEST_EVENTS",
                "Step",
                hashMapOf("key" to "value"),
                ActionResult(ActionStatus.PASSED),
                null,
                1000L,
                2000L
            )
            Recorded.receiversOf(RecordingReceiver::class.java).single().events.toList()
        }

        assertEquals(listOf("start:TEST_EVENTS.01", "finish:TEST_EVENTS.01"), events)
    }

    @Test
    fun startEventCarriesTheIdentityOfTheStepAndTheSignOfAContainer() {
        val start = withReceivers(RecordingReceiver::class.java.name) {
            ReportEmitter.stepStarted("01", "TEST_CONTAINER", "Block", 1000L, isContainer = true)
            Recorded.receiversOf(RecordingReceiver::class.java).single()
        }.starts.single()

        assertEquals("01", start.id)
        assertEquals("TEST_CONTAINER", start.parentId)
        assertEquals("TEST_CONTAINER.01", start.path)
        assertEquals("Block", start.name)
        assertEquals(1000L, start.startTime)
        assertTrue(start.isContainer, "A composite step must be marked as a container")
    }

    @Test
    fun atomicStepStartIsNotMarkedAsAContainer() {
        val receiver = withReceivers(RecordingReceiver::class.java.name) {
            ReportEmitter.stepStarted("01", "TEST_ATOMIC", "Step", 1000L, isContainer = false)
            Recorded.receiversOf(RecordingReceiver::class.java).single()
        }

        assertEquals(false, receiver.starts.single().isContainer)
        assertTrue(receiver.steps.isEmpty(), "The start event must not close the step")
    }

    @Test
    fun finishEventCarriesTheFieldsOfTheResult() {
        val finish = withReceivers(RecordingReceiver::class.java.name) {
            ReportEmitter.stepFinished(
                "01",
                "TEST_FIELDS",
                "Failing",
                hashMapOf("k" to "v"),
                ActionResult(ActionStatus.FAILED, "boom", "trace line"),
                null,
                1000L,
                2000L
            )
            Recorded.receiversOf(RecordingReceiver::class.java).single().steps.single()
        }

        assertEquals("01", finish.id)
        assertEquals("TEST_FIELDS", finish.parentId)
        assertEquals("Failing", finish.name)
        assertEquals(mapOf("k" to "v"), finish.parameters)
        assertEquals(ActionStatus.FAILED, finish.status)
        assertEquals("boom", finish.message)
        assertEquals("trace line", finish.trace)
        assertEquals(1000L, finish.startTime)
        assertEquals(2000L, finish.stopTime)
        assertTrue(finish.artifacts.isEmpty(), "The message and the trace are fields, not artifacts")
    }

    // --- Artifacts ---

    @Test
    fun finishEventCarriesTheComparisonDataAndTheErrorScreenshotAsArtifacts() {
        val comparison = ImageComparisonData(
            actualImage = createImage(),
            actualImagePath = "session/TEST_ARTIFACTS/TEST_ARTIFACTS_01.png",
            baselineImagePath = "TEST_ARTIFACTS/TEST_ARTIFACTS_01.png",
            isComparisonStep = true
        )
        val finish = withReceivers(RecordingReceiver::class.java.name) {
            ReportEmitter.stepFinished(
                "01",
                "TEST_ARTIFACTS",
                "Step",
                hashMapOf(),
                ActionResult(ActionStatus.BROKEN, "boom", "trace line", createImage()),
                comparison,
                1000L,
                2000L
            )
            Recorded.receiversOf(RecordingReceiver::class.java).single().steps.single()
        }

        assertEquals(
            2,
            finish.artifacts.size,
            "The event must carry the comparison data and the error screenshot: ${finish.artifacts}"
        )
        val screenshot = finish.artifacts.filterIsInstance<ErrorScreenshotArtifact>().single()
        assertEquals(ScreenshotConfig.errorScreenshotFormat, screenshot.image.format)
        assertTrue(screenshot.image.bytes.isNotEmpty(), "The error screenshot must be encoded")
        val comparisonArtifact = finish.artifacts.filterIsInstance<ImageComparisonArtifact>().single()
        assertEquals(comparison.actualImagePath, comparisonArtifact.comparison.actualImagePath)
        assertEquals(comparison.baselineImagePath, comparisonArtifact.comparison.baselineImagePath)
        assertEquals(comparison.isComparisonStep, comparisonArtifact.comparison.isComparisonStep)
    }

    @Test
    fun aReceiverThatDoesNotKnowAnArtifactTypeIgnoresIt() {
        val unknown = object : StepArtifact {}

        withReceivers(RecordingReceiver::class.java.name) {
            ReportEmitter.stepFinished(
                "01",
                "TEST_UNKNOWN",
                "Step",
                hashMapOf(),
                ActionResult(ActionStatus.PASSED),
                null,
                1000L,
                2000L
            )
            val receiver = Recorded.receiversOf(RecordingReceiver::class.java).single()
            val event = StepFinishedEvent(
                "02",
                "TEST_UNKNOWN",
                "Step with an unknown artifact",
                mapOf(),
                ActionStatus.PASSED,
                null,
                null,
                1000L,
                2000L,
                listOf(unknown)
            )

            receiver.stepFinished(event)

            assertEquals(
                listOf("TEST_UNKNOWN.01", "TEST_UNKNOWN.02"),
                receiver.paths(),
                "A receiver must accept an event with an artifact of an unknown type"
            )
            assertEquals(listOf(unknown), receiver.steps.last().artifacts)
        }
    }

    // --- Immutability of the parameters ---

    @Test
    fun parametersOfTheStepAreNotChangedByTheReceivers() {
        val parameters = hashMapOf("key" to "value")

        withReceivers(MutatingReceiver::class.java.name, RecordingReceiver::class.java.name) {
            ReportEmitter.stepFinished(
                "01",
                "TEST_PARAMS",
                "Step",
                parameters,
                ActionResult(ActionStatus.PASSED),
                null,
                1000L,
                2000L
            )
        }

        val mutating = Recorded.receiversOf(MutatingReceiver::class.java).single()
        val observer = Recorded.receiversOf(RecordingReceiver::class.java).single()
        assertEquals(mapOf("key" to "value"), parameters, "The parameters of the caller must stay intact")
        assertEquals(
            mapOf("key" to "value"),
            observer.steps.single().parameters,
            "The second receiver must get the parameters intact"
        )
        assertTrue(mutating.rejected, "A receiver must not be able to change the parameters of the event")
    }

    @Test
    fun comparisonPathsAreNotAddedToTheParametersOfTheStep() {
        val comparison = ImageComparisonData(
            actualImage = createImage(),
            actualImagePath = "session/TEST_PATHS/TEST_PATHS_01.png",
            baselineImagePath = "TEST_PATHS/TEST_PATHS_01.png",
            diffImagePath = "session/TEST_PATHS/TEST_PATHS_01_marked.png",
            isComparisonStep = true
        )
        val parameters = hashMapOf("k" to "v")

        val received = withReceivers(RecordingReceiver::class.java.name) {
            ReportEmitter.stepFinished(
                "01",
                "TEST_PATHS",
                "Shot",
                parameters,
                ActionResult(ActionStatus.BROKEN, "mismatch"),
                comparison,
                1000L,
                2000L
            )
            Recorded.receiversOf(RecordingReceiver::class.java).single().steps.single().parameters
        }

        assertEquals(mapOf("k" to "v"), received)
        assertEquals(mapOf("k" to "v"), parameters)
        assertTrue(
            listOf("actualImagePath", "baselineImagePath", "diffImagePath").none { it in received },
            "The paths of the comparison screenshots must not be parameters of the step: $received"
        )
    }

    // --- Isolation of failures ---

    @Test
    fun failureOfOneReceiverOnStepEventDoesNotStopTheTestAndKeepsTheEventForOthers() {
        withReceivers(FailingReceiver::class.java.name, RecordingReceiver::class.java.name) {
            ReportEmitter.stepStarted("01", "TEST_ISOLATION", "Step", 1000L, isContainer = false)
            ReportEmitter.stepFinished(
                "01",
                "TEST_ISOLATION",
                "Step",
                hashMapOf("k" to "v"),
                ActionResult(ActionStatus.PASSED),
                null,
                1000L,
                2000L
            )
        }

        val failing = Recorded.receiversOf(FailingReceiver::class.java).single()
        val observer = Recorded.receiversOf(RecordingReceiver::class.java).single()
        assertEquals(listOf("start:TEST_ISOLATION.01", "finish:TEST_ISOLATION.01"), observer.events)
        assertEquals(1, failing.startCalls)
        assertEquals(1, failing.finishCalls)
        assertEquals(mapOf("k" to "v"), observer.steps.single().parameters)
    }

    @Test
    fun failureOfOneReceiverInSetTestInfoDoesNotStopTheTest() {
        withReceivers(FailingReceiver::class.java.name, RecordingReceiver::class.java.name) {
            ReportEmitter.setTestInfo("TEST_INFO", "Test")
            ReportEmitter.stepFinished(
                "01",
                "TEST_INFO",
                "Step",
                hashMapOf(),
                ActionResult(ActionStatus.PASSED),
                null,
                1000L,
                2000L
            )
        }

        val failing = Recorded.receiversOf(FailingReceiver::class.java).single()
        val observer = Recorded.receiversOf(RecordingReceiver::class.java).single()
        assertEquals("TEST_INFO", observer.testId)
        assertEquals("Test", observer.testName)
        assertEquals(listOf("finish:TEST_INFO.01"), observer.events)
        assertEquals(1, failing.setTestInfoCalls)
    }

    @Test
    fun metadataReachesEveryReceiverAndItsListsAreReadOnly() {
        withReceivers(RecordingReceiver::class.java.name) {
            ReportEmitter.setTestMetadata(
                TestMetadata("TEST_META", "Test", listOf("A"), listOf("smoke"), RecordingReceiver::class)
            )
        }

        val observer = Recorded.receiversOf(RecordingReceiver::class.java).single()
        val metadata = assertNotNull(observer.metadata, "The receiver must get the metadata")
        assertEquals("TEST_META", metadata.id)
        assertEquals(listOf("A"), metadata.suite)
        assertEquals(listOf("smoke"), metadata.tags)
        assertEquals(RecordingReceiver::class, metadata.testClass)
        assertFailsWith<UnsupportedOperationException> {
            @Suppress("UNCHECKED_CAST")
            (metadata.suite as MutableList<String>).add("injected")
        }
    }

    @Test
    fun failureOfOneReceiverInSetTestMetadataDoesNotStopTheTest() {
        withReceivers(FailingMetadataReceiver::class.java.name, RecordingReceiver::class.java.name) {
            ReportEmitter.setTestMetadata(
                TestMetadata("TEST_META_FAIL", "Test", emptyList(), emptyList(), RecordingReceiver::class)
            )
            ReportEmitter.stepFinished(
                "01",
                "TEST_META_FAIL",
                "Step",
                hashMapOf(),
                ActionResult(ActionStatus.PASSED),
                null,
                1000L,
                2000L
            )
        }

        val failing = Recorded.receiversOf(FailingMetadataReceiver::class.java).single()
        val observer = Recorded.receiversOf(RecordingReceiver::class.java).single()
        assertEquals("TEST_META_FAIL", assertNotNull(observer.metadata).id)
        assertEquals(listOf("finish:TEST_META_FAIL.01"), observer.events)
        assertEquals(1, failing.setTestMetadataCalls)
    }

    @Test
    fun failureOfReceiverOnStartDoesNotPreventTheFinish() {
        withReceivers(FailingReceiver::class.java.name, RecordingReceiver::class.java.name) {
            ReportEmitter.stepStarted("01", "TEST_START_FAIL", "Step", 1000L, isContainer = false)
            ReportEmitter.stepFinished(
                "01",
                "TEST_START_FAIL",
                "Step",
                hashMapOf(),
                ActionResult(ActionStatus.PASSED),
                null,
                1000L,
                2000L
            )
        }

        val observer = Recorded.receiversOf(RecordingReceiver::class.java).single()
        assertEquals(listOf("start:TEST_START_FAIL.01", "finish:TEST_START_FAIL.01"), observer.events)
    }

    @Test
    fun failureOfReceiverIsLoggedAsAnErrorWithItsClassAndTheStep() {
        val output = captureLog(LogLevel.INFO) {
            withReceivers(FailingReceiver::class.java.name, RecordingReceiver::class.java.name) {
                ReportEmitter.stepFinished(
                    "01",
                    "TEST_LOG",
                    "Step",
                    hashMapOf(),
                    ActionResult(ActionStatus.PASSED),
                    null,
                    1000L,
                    2000L
                )
            }
        }

        val line = output.lines().firstOrNull { it.contains("ERROR") && it.contains("TEST_LOG.01") }
        assertNotNull(line, "A failure of a receiver must be logged as an error with the step: $output")
        assertTrue(
            line.contains(FailingReceiver::class.java.name),
            "The log line must name the class of the receiver: $line"
        )
        assertTrue(
            output.lines().none { it.contains("WARN") && it.contains("TEST_LOG.01") },
            "A failure of a receiver must not be logged as a warning: $output"
        )
    }

    @Test
    fun failureOfReceiverInSetTestInfoIsLoggedAsAnErrorWithItsClassAndTheTest() {
        val output = captureLog(LogLevel.INFO) {
            withReceivers(FailingReceiver::class.java.name, RecordingReceiver::class.java.name) {
                ReportEmitter.setTestInfo("TEST_INFO_LOG", "Test")
            }
        }

        val line = output.lines().firstOrNull { it.contains("ERROR") && it.contains("TEST_INFO_LOG") }
        assertNotNull(line, "A failure of a receiver must be logged as an error with the test: $output")
        assertTrue(
            line.contains(FailingReceiver::class.java.name),
            "The log line must name the class of the receiver: $line"
        )
        assertTrue(
            output.lines().none { it.contains("WARN") && it.contains("TEST_INFO_LOG") },
            "A failure of a receiver must not be logged as a warning: $output"
        )
    }

    @Test
    fun stackOverflowErrorOfReceiverStopsTheTest() {
        // A stack overflow is an error of the virtual machine: it is not isolated and aborts the run.
        assertCriticalErrorStopsTheTest(StackOverflowReceiver::class.java.name, "TEST_SOE") { error ->
            assertTrue(error is StackOverflowError, "The error must be a stack overflow: $error")
        }
    }

    @Test
    fun virtualMachineErrorOfReceiverStopsTheTest() {
        assertCriticalErrorStopsTheTest(VirtualMachineErrorReceiver::class.java.name, "TEST_VME") { error ->
            assertTrue(error is VirtualMachineError, "The error must be an error of the virtual machine: $error")
        }
    }

    @Test
    fun linkageErrorOfReceiverStopsTheTest() {
        assertCriticalErrorStopsTheTest(LinkageErrorReceiver::class.java.name, "TEST_LINKAGE") { error ->
            assertTrue(error is LinkageError, "The error must be a linkage error: $error")
        }
    }

    @Test
    @Suppress("DEPRECATION")
    fun threadDeathOfReceiverStopsTheTest() {
        assertCriticalErrorStopsTheTest(ThreadDeathReceiver::class.java.name, "TEST_THREAD_DEATH") { error ->
            assertTrue(error is ThreadDeath, "The error must be the death of a thread: $error")
        }
    }

    @Test
    fun notImplementedErrorOfReceiverStopsTheTest() {
        // An error of a method that is not implemented is not isolated: it aborts the run.
        assertCriticalErrorStopsTheTest(NotImplementedErrorReceiver::class.java.name, "TEST_NOT_IMPLEMENTED") { error ->
            assertTrue(error is NotImplementedError, "The error must be an error of a method: $error")
        }
    }

    @Test
    fun criticalErrorOfReceiverInCreateSessionIsNotCaught() {
        try {
            MainConfig.reporterImpl.clear()
            MainConfig.reporterImpl.add(CriticalCreateReceiver::class.java.name)
            assertFailsWith<TestVirtualMachineError> {
                ReporterSession.createSession()
            }
        } finally {
            ReporterSession.closeSession()
        }
    }

    @Test
    fun criticalErrorOfReceiverInCloseSessionIsNotCaught() {
        try {
            MainConfig.reporterImpl.clear()
            MainConfig.reporterImpl.add(CriticalQuitReceiver::class.java.name)
            ReporterSession.createSession()
            assertFailsWith<TestVirtualMachineError> {
                ReporterSession.closeSession()
            }
        } finally {
            ReporterSession.closeSession()
        }
    }

    @Test
    fun failureOfReceiverInCreateSessionIsIsolated() {
        try {
            MainConfig.reporterImpl.clear()
            MainConfig.reporterImpl.add(FailingCreateReceiver::class.java.name)
            MainConfig.reporterImpl.add(RecordingReceiver::class.java.name)
            ReporterSession.createSession()

            assertEquals(1, ReporterSession.getSession().size)
            assertTrue(
                ReporterSession.getSession().single() is RecordingReceiver,
                "The receiver that was created must serve the session"
            )
        } finally {
            ReporterSession.closeSession()
        }
    }

    @Test
    fun failureOfReceiverInCloseSessionIsIsolated() {
        try {
            MainConfig.reporterImpl.clear()
            MainConfig.reporterImpl.add(FailingQuitReceiver::class.java.name)
            MainConfig.reporterImpl.add(RecordingReceiver::class.java.name)
            ReporterSession.createSession()
            ReporterSession.closeSession()

            val observer = Recorded.receiversOf(RecordingReceiver::class.java).single()
            assertTrue(observer.closed, "The other receivers must be closed after a failure of one of them")
        } finally {
            ReporterSession.closeSession()
        }
    }

    // --- The encoding of the error screenshot ---

    @Test
    fun errorScreenshotIsEncodedOnceForAllTheReceivers() {
        val output = captureLog(LogLevel.DEBUG) {
            withReceivers(RecordingReceiver::class.java.name, RecordingReceiver::class.java.name) {
                ReportEmitter.stepFinished(
                    "01",
                    "TEST_ENCODING",
                    "Step",
                    hashMapOf(),
                    ActionResult(ActionStatus.FAILED, "boom", null, createImage()),
                    null,
                    1000L,
                    2000L
                )
            }
        }

        val receivers = Recorded.receiversOf(RecordingReceiver::class.java)
        assertEquals(2, receivers.size, "Both receivers must serve the session")
        val screenshots = receivers.map { receiver ->
            receiver.steps.single().artifacts.filterIsInstance<ErrorScreenshotArtifact>().single().image
        }
        assertEquals(screenshots[0].format, screenshots[1].format)
        assertEquals(screenshots[0].bytes.size, screenshots[1].bytes.size)
        assertTrue(screenshots[0].bytes.contentEquals(screenshots[1].bytes), "Both receivers must get the same bytes")
        val encodingLines = output.lines().filter { it.contains("Error screenshot of step TEST_ENCODING.01 encoded") }
        assertEquals(1, encodingLines.size, "The error screenshot must be encoded once: $output")
    }

    // --- Session that has not been created ---

    @Test
    fun getSessionWithoutASessionReturnsAnEmptyListAndDoesNotFailTheTest() {
        ReporterSession.closeSession()
        val output = captureLog(LogLevel.INFO) {
            val session = ReporterSession.getSession()
            assertTrue(session.isEmpty(), "The session without a session must be empty: $session")
            ReportEmitter.setTestInfo("TEST_NO_SESSION", "Test")
            ReportEmitter.stepStarted("01", "TEST_NO_SESSION", "Step", 1000L, isContainer = false)
            ReportEmitter.stepFinished(
                "01",
                "TEST_NO_SESSION",
                "Step",
                hashMapOf(),
                ActionResult(ActionStatus.PASSED),
                null,
                1000L,
                2000L
            )
        }

        assertTrue(
            output.contains("Reporter session not created"),
            "The missing session must be logged: $output"
        )
    }

    // --- Support ---

    /**
     * Runs [block] with a session that serves the receivers with the given class names, and returns
     * the statics to their previous state afterwards.
     */
    private fun <T> withReceivers(vararg classNames: String, block: () -> T): T {
        Recorded.clear()
        MainConfig.reporterImpl.clear()
        MainConfig.reporterImpl.addAll(classNames)
        ReporterSession.createSession()
        try {
            return block()
        } finally {
            ReporterSession.closeSession()
            MainConfig.reporterImpl.clear()
            MainConfig.reporterImpl.addAll(previousReporters)
        }
    }

    private fun assertCriticalErrorStopsTheTest(className: String, testId: String, check: (Throwable) -> Unit) {
        val error = assertFailsWith<Throwable> {
            withReceivers(className, RecordingReceiver::class.java.name) {
                ReportEmitter.stepFinished(
                    "01",
                    testId,
                    "Step",
                    hashMapOf(),
                    ActionResult(ActionStatus.PASSED),
                    null,
                    1000L,
                    2000L
                )
            }
        }

        check(error)
        val observer = Recorded.receiversOf(RecordingReceiver::class.java).single()
        assertTrue(
            observer.events.isEmpty(),
            "A critical error of a receiver must abort the test before the other receivers get the event: ${observer.events}"
        )
    }

    private fun <T> captureLog(level: LogLevel, block: () -> T): String {
        val originalOut = System.out
        val captured = ByteArrayOutputStream()
        Logger.level = level
        System.setOut(PrintStream(captured, true))
        try {
            block()
        } finally {
            System.setOut(originalOut)
            Logger.level = previousLevel
        }
        return captured.toString()
    }

    private fun createImage(): BufferedImage {
        val image = BufferedImage(8, 6, BufferedImage.TYPE_INT_RGB)
        val graphics = image.createGraphics()
        try {
            graphics.color = Color.WHITE
            graphics.fillRect(0, 0, image.width, image.height)
        } finally {
            graphics.dispose()
        }
        return image
    }

    /** The receivers the sessions have created, so a test reaches the instances by their class. */
    object Recorded {
        private val receivers: MutableList<ReportReceiver> = CopyOnWriteArrayList()

        fun add(receiver: ReportReceiver) {
            receivers.add(receiver)
        }

        fun clear() {
            receivers.clear()
        }

        @Suppress("UNCHECKED_CAST")
        fun <T : ReportReceiver> receiversOf(type: Class<T>): List<T> = receivers.filter { type.isInstance(it) } as List<T>
    }

    /** A receiver that records the events it gets. */
    class RecordingReceiver : ReportReceiver {
        val starts: MutableList<StepStartedEvent> = CopyOnWriteArrayList()
        val steps: MutableList<StepFinishedEvent> = CopyOnWriteArrayList()
        val events: MutableList<String> = CopyOnWriteArrayList()

        @Volatile
        var testId: String? = null

        @Volatile
        var testName: String? = null

        @Volatile
        var metadata: TestMetadata? = null

        @Volatile
        var closed: Boolean = false

        init {
            Recorded.add(this)
        }

        override fun setTestInfo(testId: String, testName: String) {
            this.testId = testId
            this.testName = testName
        }

        override fun setTestMetadata(metadata: TestMetadata) {
            this.metadata = metadata
        }

        override fun stepStarted(event: StepStartedEvent) {
            starts.add(event)
            events.add("start:${event.path}")
        }

        override fun stepFinished(event: StepFinishedEvent) {
            steps.add(event)
            events.add("finish:${event.path}")
        }

        override fun quit() {
            closed = true
        }

        fun paths(): List<String> = steps.map { it.path }
    }

    /** A receiver that tries to change the parameters of the event and records the attempt. */
    class MutatingReceiver : ReportReceiver {
        @Volatile
        var rejected: Boolean = false

        init {
            Recorded.add(this)
        }

        override fun setTestInfo(testId: String, testName: String) = Unit

        override fun stepFinished(event: StepFinishedEvent) {
            try {
                @Suppress("UNCHECKED_CAST")
                (event.parameters as MutableMap<String, String>)["actualImagePath"] = "injected"
            } catch (e: UnsupportedOperationException) {
                rejected = true
            }
        }

        override fun quit() = Unit
    }

    /** A receiver that fails when it gets the metadata of the test. */
    class FailingMetadataReceiver : ReportReceiver {
        @Volatile
        var setTestMetadataCalls: Int = 0

        init {
            Recorded.add(this)
        }

        override fun setTestInfo(testId: String, testName: String) = Unit

        override fun setTestMetadata(metadata: TestMetadata) {
            setTestMetadataCalls++
            throw IllegalStateException("the receiver fails in setTestMetadata")
        }

        override fun stepFinished(event: StepFinishedEvent) = Unit

        override fun quit() = Unit
    }

    /** A receiver that fails in every entry point. */
    class FailingReceiver : ReportReceiver {
        @Volatile
        var setTestInfoCalls: Int = 0

        @Volatile
        var startCalls: Int = 0

        @Volatile
        var finishCalls: Int = 0

        init {
            Recorded.add(this)
        }

        override fun setTestInfo(testId: String, testName: String) {
            setTestInfoCalls++
            throw IllegalStateException("the receiver fails in setTestInfo")
        }

        override fun stepStarted(event: StepStartedEvent) {
            startCalls++
            throw IllegalStateException("the receiver fails on the start of a step")
        }

        override fun stepFinished(event: StepFinishedEvent) {
            finishCalls++
            throw IllegalStateException("the receiver fails on the finish of a step")
        }

        override fun quit() {
            throw IllegalStateException("the receiver fails on quit")
        }
    }

    /** A receiver that fails while it is created. */
    class FailingCreateReceiver : ReportReceiver {
        init {
            Recorded.add(this)
            throw IllegalStateException("the receiver fails on creation")
        }

        override fun setTestInfo(testId: String, testName: String) = Unit

        override fun stepFinished(event: StepFinishedEvent) = Unit

        override fun quit() = Unit
    }

    /** A receiver that fails while the session is closed. */
    class FailingQuitReceiver : ReportReceiver {
        init {
            Recorded.add(this)
        }

        override fun setTestInfo(testId: String, testName: String) = Unit

        override fun stepFinished(event: StepFinishedEvent) = Unit

        override fun quit() {
            throw IllegalStateException("the receiver fails on quit")
        }
    }

    /** A receiver that throws an error of the virtual machine while it is created. */
    class CriticalCreateReceiver : ReportReceiver {
        init {
            throw TestVirtualMachineError("the virtual machine failed on creation")
        }

        override fun setTestInfo(testId: String, testName: String) = Unit

        override fun stepFinished(event: StepFinishedEvent) = Unit

        override fun quit() = Unit
    }

    /** A receiver that throws an error of the virtual machine while the session is closed. */
    class CriticalQuitReceiver : ReportReceiver {
        override fun setTestInfo(testId: String, testName: String) = Unit

        override fun stepFinished(event: StepFinishedEvent) = Unit

        override fun quit() {
            throw TestVirtualMachineError("the virtual machine failed on quit")
        }
    }

    /** A receiver that fails on the finish of a step with a stack overflow. */
    class StackOverflowReceiver : ReportReceiver {
        override fun setTestInfo(testId: String, testName: String) = Unit

        override fun stepFinished(event: StepFinishedEvent) {
            throw StackOverflowError("the stack is over")
        }

        override fun quit() = Unit
    }

    /** A receiver that fails on the finish of a step with an error of the virtual machine. */
    class VirtualMachineErrorReceiver : ReportReceiver {
        override fun setTestInfo(testId: String, testName: String) = Unit

        override fun stepFinished(event: StepFinishedEvent) {
            throw TestVirtualMachineError("the virtual machine failed")
        }

        override fun quit() = Unit
    }

    /** A receiver that fails on the finish of a step with a linkage error. */
    class LinkageErrorReceiver : ReportReceiver {
        override fun setTestInfo(testId: String, testName: String) = Unit

        override fun stepFinished(event: StepFinishedEvent) {
            throw LinkageError("the linkage failed")
        }

        override fun quit() = Unit
    }

    /** A receiver that fails on the finish of a step with the death of a thread. */
    class ThreadDeathReceiver : ReportReceiver {
        override fun setTestInfo(testId: String, testName: String) = Unit

        override fun stepFinished(event: StepFinishedEvent) {
            @Suppress("DEPRECATION")
            throw ThreadDeath()
        }

        override fun quit() = Unit
    }

    /** A receiver that fails on the finish of a step with an error of a method that is not implemented. */
    class NotImplementedErrorReceiver : ReportReceiver {
        override fun setTestInfo(testId: String, testName: String) = Unit

        override fun stepFinished(event: StepFinishedEvent) {
            throw NotImplementedError("the method is not implemented")
        }

        override fun quit() = Unit
    }
}

/** An error of the virtual machine that the test creates itself. */
private class TestVirtualMachineError(message: String) : VirtualMachineError(message)
