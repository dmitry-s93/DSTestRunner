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

import action.ActionStatus
import reporter.ReporterSession
import storage.ValueStorage
import java.lang.reflect.InvocationTargetException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Checks the execution of the steps of [TestBuilder]: the isolation of the state of the levels of
 * nesting, the path of the steps, the statuses of the composite and the atomic steps, the blocks
 * `before` / `steps` / `after`, the handling of the errors of the code of a test.
 */
class TestBuilderTest {
    @AfterTest
    fun restoreState() {
        Thread.interrupted()
        ValueStorage.clear()
    }

    // --- State and isolation ---

    @Test
    fun nestedStepsKeepTheFullPath() {
        val reporter = withReporter {
            testBuilder("TEST") {
                steps {
                    step("01", "Level one") {
                        steps {
                            step("02", "Level two") {
                                steps {
                                    step("03", passed("Leaf"))
                                }
                            }
                        }
                    }
                }
            }
            RecordingReporter.forTest("TEST")
        }

        assertEquals(
            listOf("TEST.01.02.03", "TEST.01.02", "TEST.01"),
            reporter.paths()
        )
        assertEquals(ActionStatus.PASSED, reporter.step("TEST.01.02.03")?.status)
        assertEquals("Leaf", reporter.step("TEST.01.02.03")?.name)
        assertEquals(ActionStatus.PASSED, reporter.step("TEST.01.02")?.status)
        assertEquals(ActionStatus.PASSED, reporter.step("TEST.01")?.status)
    }

    @Test
    fun nestedStepDoesNotOverwriteTheRequiredFlagOfTheParent() {
        val reporter = withReporter {
            testBuilder("TEST_REQ") {
                steps {
                    step("01", "Block") {
                        steps {
                            step("01", testAction(ActionStatus.FAILED, "Optional failing") { optional() })
                            step("02", passed("Required passing"))
                            step("03", actionData(ActionStatus.FAILED, "Required failing"))
                            step("04", passed("After the failing step"))
                        }
                    }
                }
            }
            RecordingReporter.forTest("TEST_REQ")
        }

        assertEquals(
            listOf("TEST_REQ.01.01", "TEST_REQ.01.02", "TEST_REQ.01.03", "TEST_REQ.01"),
            reporter.paths()
        )
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_REQ.01.01")?.status)
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_REQ.01.02")?.status)
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_REQ.01.03")?.status)
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_REQ.01")?.status)
        assertNull(reporter.step("TEST_REQ.01.04"))
    }

    @Test
    fun optionalityDoesNotSpreadToTheNeighbourStep() {
        val reporter = withReporter {
            testBuilder("TEST_NEIGHBOUR") {
                steps {
                    step("01", testAction(ActionStatus.FAILED, "Optional failing") { optional() })
                    step("02", actionData(ActionStatus.FAILED, "Required failing"))
                    step("03", passed("After the failing step"))
                }
            }
            RecordingReporter.forTest("TEST_NEIGHBOUR")
        }

        assertEquals(listOf("TEST_NEIGHBOUR.01", "TEST_NEIGHBOUR.02"), reporter.paths())
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_NEIGHBOUR.01")?.status)
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_NEIGHBOUR.02")?.status)
    }

    @Test
    fun failureOfAnOptionalCompositeStepDoesNotMakeTheNextStepOptional() {
        val reporter = withReporter {
            testBuilder("TEST_OPTIONAL_BLOCK") {
                steps {
                    step("01", "Optional block") {
                        optional()
                        steps {
                            step("01", actionData(ActionStatus.FAILED, "Failing"))
                        }
                    }
                    step("02", "Required block") {
                        steps {
                            step("01", actionData(ActionStatus.FAILED, "Failing"))
                        }
                        after {
                            step("01_after", passed("Cleanup of the required block"))
                        }
                    }
                    step("03", "After the failing block") { }
                }
            }
            RecordingReporter.forTest("TEST_OPTIONAL_BLOCK")
        }

        assertEquals(
            listOf("TEST_OPTIONAL_BLOCK.01.01", "TEST_OPTIONAL_BLOCK.01", "TEST_OPTIONAL_BLOCK.02.01", "TEST_OPTIONAL_BLOCK.02"),
            reporter.paths()
        )
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_OPTIONAL_BLOCK.01")?.status)
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_OPTIONAL_BLOCK.02")?.status)
        assertNull(reporter.step("TEST_OPTIONAL_BLOCK.03"))
    }

    @Test
    fun twoInstancesInDifferentThreadsDoNotShareState() {
        val threadCount = 2
        val stepsPerThread = 50
        val ready = CountDownLatch(threadCount)
        val start = CountDownLatch(1)
        val errors = CopyOnWriteArrayList<Throwable>()
        withReporterConfig {
            val threads = (1..threadCount).map { number ->
                Thread {
                    val testId = "TEST_PARALLEL_$number"
                    ReporterSession.createSession()
                    try {
                        ready.countDown()
                        start.await()
                        testBuilder(testId) {
                            steps {
                                repeat(stepsPerThread) { index ->
                                    step("%02d".format(index + 1), "Block $number-$index") {
                                        steps {
                                            step("01", testAction(ActionStatus.FAILED, "Optional") { optional() })
                                            step("02", passed("Passing"))
                                        }
                                    }
                                }
                            }
                        }
                        val reporter = RecordingReporter.forTest(testId)
                        assertTrue(
                            reporter.paths().all { it.startsWith("$testId.") },
                            "The steps of the test $testId must keep its own path: ${reporter.paths()}"
                        )
                        assertEquals(stepsPerThread * 3, reporter.steps.size)
                        assertEquals(stepsPerThread * 2, reporter.steps.count { it.status == ActionStatus.FAILED })
                        assertEquals(stepsPerThread, reporter.steps.count { it.status == ActionStatus.PASSED })
                    } catch (e: Throwable) {
                        errors.add(e)
                    } finally {
                        ReporterSession.closeSession()
                    }
                }
            }
            threads.forEach { it.start() }
            assertTrue(ready.await(5, TimeUnit.SECONDS), "The threads did not start")
            start.countDown()
            threads.forEach { it.join() }
        }

        assertTrue(errors.isEmpty(), "The threads failed: $errors")
    }

    // --- Kinds of steps ---

    @Test
    fun compositeStepAggregatesTheStatusOfItsSteps() {
        val reporter = withReporter {
            testBuilder("TEST_AGGREGATE") {
                steps {
                    step("01", "Passing block") {
                        steps { step("01", passed("Passing")) }
                    }
                    step("02", "Failing block") {
                        optional()
                        steps { step("01", actionData(ActionStatus.FAILED, "Failing")) }
                    }
                    step("03", "Broken block") {
                        optional()
                        steps { step("01", actionData(ActionStatus.BROKEN, "Broken")) }
                    }
                    step("04", "Block with both") {
                        optional()
                        steps {
                            step("01", testAction(ActionStatus.BROKEN, "Optional broken") { optional() })
                            step("02", actionData(ActionStatus.FAILED, "Failing"))
                        }
                    }
                }
            }
            RecordingReporter.forTest("TEST_AGGREGATE")
        }

        assertEquals(ActionStatus.PASSED, reporter.step("TEST_AGGREGATE.01")?.status)
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_AGGREGATE.02")?.status)
        assertEquals(ActionStatus.BROKEN, reporter.step("TEST_AGGREGATE.03")?.status)
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_AGGREGATE.04")?.status)
    }

    @Test
    fun ownErrorOfACompositeStepIsAggregatedWithItsSteps() {
        val reporter = withReporter {
            testBuilder("TEST_OWN_ERROR") {
                steps {
                    step("01", "Block with a passing step and an error") {
                        optional()
                        steps { step("01", passed("Passing")) }
                        throw IllegalStateException("error in the body of the step")
                    }
                    step("02", "Block with a failed step and an error") {
                        optional()
                        steps { step("01", actionData(ActionStatus.FAILED, "Failing")) }
                        throw IllegalStateException("error in the body of the step")
                    }
                }
            }
            RecordingReporter.forTest("TEST_OWN_ERROR")
        }

        assertEquals(ActionStatus.BROKEN, reporter.step("TEST_OWN_ERROR.01")?.status)
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_OWN_ERROR.01.01")?.status)
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_OWN_ERROR.02")?.status)
    }

    @Test
    fun emptyCompositeStepIsPassedAndReported() {
        val reporter = withReporter {
            testBuilder("TEST_EMPTY") {
                steps {
                    step("01", "Empty block") { }
                    step("02", "Block without a branch") {
                        steps {
                            if (false) {
                                step("01", passed("Not executed"))
                            }
                        }
                    }
                    step("03", "Parent") {
                        steps {
                            step("01", "Empty child") { }
                        }
                    }
                }
            }
            RecordingReporter.forTest("TEST_EMPTY")
        }

        assertEquals(
            listOf("TEST_EMPTY.01", "TEST_EMPTY.02", "TEST_EMPTY.03.01", "TEST_EMPTY.03"),
            reporter.paths()
        )
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_EMPTY.01")?.status)
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_EMPTY.02")?.status)
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_EMPTY.03")?.status)
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_EMPTY.03.01")?.status)
    }

    @Test
    fun atomicStepDoesNotChangeThePathOfTheNextStep() {
        val reporter = withReporter {
            testBuilder("TEST_ATOMIC") {
                steps {
                    step("01", passed("First"))
                    step("02", passed("Second"))
                    step("03", "Block") {
                        steps {
                            step("01", passed("Inside the block"))
                        }
                    }
                    step("04", passed("After the block"))
                }
            }
            RecordingReporter.forTest("TEST_ATOMIC")
        }

        assertEquals(
            listOf("TEST_ATOMIC.01", "TEST_ATOMIC.02", "TEST_ATOMIC.03.01", "TEST_ATOMIC.03", "TEST_ATOMIC.04"),
            reporter.paths()
        )
    }

    // --- Hooks ---

    @Test
    fun afterRunsWhenBeforeFailed() {
        lateinit var reporter: RecordingReporter
        val output = captureOutput {
            reporter = withReporter {
                testBuilder("TEST_AFTER_AFTER_BEFORE") {
                    before {
                        step("01_before", actionData(ActionStatus.FAILED, "Failing step of before"))
                    }
                    steps {
                        step("01", passed("Skipped step of the main scenario"))
                    }
                    after {
                        step("01_after", passed("Cleanup"))
                    }
                }
                RecordingReporter.forTest("TEST_AFTER_AFTER_BEFORE")
            }
        }

        assertEquals(listOf("TEST_AFTER_AFTER_BEFORE.01_before"), reporter.paths())
        assertTrue(output.contains("TEST_AFTER_AFTER_BEFORE.01_after"), "The step of after must be logged: $output")
        assertTrue(!output.contains("TEST_AFTER_AFTER_BEFORE.01 "), "The steps must be skipped: $output")
    }

    @Test
    fun afterRunsWhenTheMainScenarioFailed() {
        lateinit var reporter: RecordingReporter
        val output = captureOutput {
            reporter = withReporter {
                testBuilder("TEST_AFTER_AFTER_STEPS") {
                    steps {
                        step("01", actionData(ActionStatus.FAILED, "Failing step"))
                        step("02", passed("Skipped step"))
                    }
                    after {
                        step("01_after", passed("Cleanup"))
                    }
                }
                RecordingReporter.forTest("TEST_AFTER_AFTER_STEPS")
            }
        }

        assertEquals(listOf("TEST_AFTER_AFTER_STEPS.01"), reporter.paths())
        assertTrue(output.contains("TEST_AFTER_AFTER_STEPS.01_after"), "The step of after must be logged: $output")
        assertTrue(!output.contains("TEST_AFTER_AFTER_STEPS.02 "), "The step after the failure must be skipped: $output")
    }

    @Test
    fun failingStepOfAfterStopsTheRestOfTheBlock() {
        lateinit var reporter: RecordingReporter
        val output = captureOutput {
            reporter = withReporter {
                testBuilder("TEST_AFTER_STOP") {
                    steps {
                        step("01", "Block") {
                            steps {
                                step("01", actionData(ActionStatus.FAILED, "Failing step of the scenario"))
                            }
                            after {
                                step("01_after", actionData(ActionStatus.FAILED, "Failing cleanup"))
                                step("02_after", passed("Skipped cleanup"))
                            }
                        }
                    }
                }
                RecordingReporter.forTest("TEST_AFTER_STOP")
            }
        }

        assertEquals(listOf("TEST_AFTER_STOP.01.01", "TEST_AFTER_STOP.01.01_after", "TEST_AFTER_STOP.01"), reporter.paths())
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_AFTER_STOP.01.01_after")?.status)
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_AFTER_STOP.01")?.status)
        assertNull(reporter.step("TEST_AFTER_STOP.01.02_after"))
        assertTrue(!output.contains("TEST_AFTER_STOP.01.02_after"), "The skipped cleanup must not be logged: $output")
    }

    @Test
    fun optionalStepOfAfterDoesNotStopTheRestOfTheBlock() {
        lateinit var reporter: RecordingReporter
        val output = captureOutput {
            reporter = withReporter {
                testBuilder("TEST_AFTER_OPTIONAL") {
                    steps {
                        step("01", "Block") {
                            steps {
                                step("01", actionData(ActionStatus.FAILED, "Failing step of the scenario"))
                            }
                            after {
                                step("01_after", testAction(ActionStatus.FAILED, "Optional failing cleanup") { optional() })
                                step("02_after", passed("Required passing cleanup"))
                            }
                        }
                    }
                }
                RecordingReporter.forTest("TEST_AFTER_OPTIONAL")
            }
        }

        assertEquals(
            listOf("TEST_AFTER_OPTIONAL.01.01", "TEST_AFTER_OPTIONAL.01.01_after", "TEST_AFTER_OPTIONAL.01"),
            reporter.paths()
        )
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_AFTER_OPTIONAL.01.01_after")?.status)
        assertTrue(output.contains("TEST_AFTER_OPTIONAL.01.02_after"), "The passing cleanup must be executed: $output")
    }

    @Test
    fun failingStepOfBeforeInAnOptionalStepDoesNotAbortTheTest() {
        lateinit var reporter: RecordingReporter
        val output = captureOutput {
            reporter = withReporter {
                testBuilder("TEST_BEFORE_STEP_OPTIONAL") {
                    steps {
                        step("01", "Optional block") {
                            optional()
                            before {
                                step("01_before", actionData(ActionStatus.FAILED, "Failing step of before"))
                            }
                            steps {
                                step("01", passed("Skipped step of the main scenario"))
                            }
                            after {
                                step("01_after", passed("Cleanup"))
                            }
                        }
                        step("02", "Next block") {
                            steps { step("01", passed("Step of the next block")) }
                        }
                    }
                }
                RecordingReporter.forTest("TEST_BEFORE_STEP_OPTIONAL")
            }
        }

        assertEquals(
            listOf("TEST_BEFORE_STEP_OPTIONAL.01.01_before", "TEST_BEFORE_STEP_OPTIONAL.01", "TEST_BEFORE_STEP_OPTIONAL.02.01", "TEST_BEFORE_STEP_OPTIONAL.02"),
            reporter.paths()
        )
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_BEFORE_STEP_OPTIONAL.01")?.status)
        assertNull(reporter.step("TEST_BEFORE_STEP_OPTIONAL.01.01"))
        assertTrue(output.contains("TEST_BEFORE_STEP_OPTIONAL.01.01_after"), "The step of after must be logged: $output")
    }

    @Test
    fun failingBeforeOfAnOptionalStepDoesNotAbortTheTest() {
        lateinit var reporter: RecordingReporter
        val output = captureOutput {
            reporter = withReporter {
                testBuilder("TEST_BEFORE_OPTIONAL") {
                    steps {
                        step("01", "Optional block") {
                            optional()
                            before {
                                step("01_before", passed("Passing step of before"))
                                throw IllegalStateException("error in the before block")
                            }
                            steps {
                                step("01", passed("Skipped step of the main scenario"))
                            }
                            after {
                                step("01_after", passed("Cleanup"))
                            }
                        }
                        step("02", "Next block") {
                            steps { step("01", passed("Step of the next block")) }
                        }
                    }
                }
                RecordingReporter.forTest("TEST_BEFORE_OPTIONAL")
            }
        }

        assertEquals(
            listOf("TEST_BEFORE_OPTIONAL.01", "TEST_BEFORE_OPTIONAL.02.01", "TEST_BEFORE_OPTIONAL.02"),
            reporter.paths()
        )
        assertEquals(ActionStatus.BROKEN, reporter.step("TEST_BEFORE_OPTIONAL.01")?.status)
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_BEFORE_OPTIONAL.02")?.status)
        assertNull(reporter.step("TEST_BEFORE_OPTIONAL.01.01"))
        assertTrue(output.contains("TEST_BEFORE_OPTIONAL.01.01_after"), "The step of after must be logged: $output")
        assertTrue(!output.contains("TEST_BEFORE_OPTIONAL.01.01 "), "The steps must be skipped: $output")
    }

    @Test
    fun hookFlagsDoNotStaySetAfterAnError() {
        val reporter = withReporter {
            testBuilder("TEST_HOOK_FLAGS") {
                before {
                    step("01_before", "Optional block with an error") {
                        optional()
                        throw IllegalStateException("error in the step of before")
                    }
                }
                steps {
                    step("01", passed("Step of the main scenario"))
                }
                after {
                    step("01_after", passed("Cleanup"))
                }
            }
            RecordingReporter.forTest("TEST_HOOK_FLAGS")
        }

        assertEquals(listOf("TEST_HOOK_FLAGS.01_before", "TEST_HOOK_FLAGS.01"), reporter.paths())
        assertEquals(ActionStatus.BROKEN, reporter.step("TEST_HOOK_FLAGS.01_before")?.status)
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_HOOK_FLAGS.01")?.status)
    }

    @Test
    fun passingStepsOfHooksAreNotReportedAndFailingOnesAre() {
        val passingReporter = withReporter {
            testBuilder("TEST_HOOKS_PASSED") {
                before {
                    step("01_before", passed("Passing step of before"))
                }
                steps {
                    step("01", passed("Step of the main scenario"))
                }
                after {
                    step("01_after", passed("Passing step of after"))
                }
            }
            RecordingReporter.forTest("TEST_HOOKS_PASSED")
        }
        val failingReporter = withReporter {
            testBuilder("TEST_HOOKS_FAILED") {
                before {
                    step("01_before", passed("Passing step of before"))
                    step("02_before", actionData(ActionStatus.FAILED, "Failing step of before"))
                }
                steps {
                    step("01", passed("Skipped step of the main scenario"))
                }
                after {
                    step("01_after", passed("Passing step of after"))
                }
            }
            RecordingReporter.forTest("TEST_HOOKS_FAILED")
        }

        assertEquals(listOf("TEST_HOOKS_PASSED.01"), passingReporter.paths())
        assertEquals(listOf("TEST_HOOKS_FAILED.02_before"), failingReporter.paths())
        assertEquals(ActionStatus.FAILED, failingReporter.step("TEST_HOOKS_FAILED.02_before")?.status)
    }

    // --- Errors and closing of a step ---

    @Test
    fun errorInTheBodyOfACompositeStepClosesItAsBroken() {
        lateinit var reporter: RecordingReporter
        val output = captureOutput {
            reporter = withReporter {
                testBuilder("TEST_ERROR") {
                    steps {
                        step("01", "Block") {
                            optional()
                            throw IllegalStateException("error in the body of the step")
                        }
                    }
                }
                RecordingReporter.forTest("TEST_ERROR")
            }
        }

        val step = assertNotNull(reporter.step("TEST_ERROR.01"))
        assertEquals(ActionStatus.BROKEN, step.status)
        assertTrue(step.stopTime >= step.startTime, "The step must be closed with a stop time: $step")
        assertTrue(output.contains("TEST_ERROR.01"), "The step must be logged with its path: $output")
    }

    @Test
    fun errorInTheBodyOfACompositeStepIsLoggedWithThePath() {
        val output = captureOutput {
            withReporter {
                testBuilder("TEST_LOG_PATH") {
                    steps {
                        step("01", "Outer block") {
                            optional()
                            steps {
                                step("02", "Inner block") {
                                    optional()
                                    throw IllegalStateException("error in the nested step")
                                }
                            }
                        }
                    }
                }
            }
        }

        val stepLine = output.lines().firstOrNull { it.contains("TEST_LOG_PATH.01.02") }
        assertNotNull(stepLine, "The failing step must be logged with its path: $output")
        assertTrue(stepLine.contains("BROKEN"), "The logged status must be BROKEN: $stepLine")
    }

    @Test
    fun assertionErrorInAStepIsCaught() {
        val reporter = withReporter {
            testBuilder("TEST_ASSERTION") {
                steps {
                    step("01", "Block with an assertion error") {
                        optional()
                        throw AssertionError("boom")
                    }
                    step("02", "Block with an assertion error in before") {
                        optional()
                        before { throw AssertionError("boom in before") }
                        steps { step("01", passed("Skipped")) }
                    }
                    step("03", "Block with an assertion error in after") {
                        optional()
                        after { throw AssertionError("boom in after") }
                    }
                    step("04", "Block with an assertion error in steps") {
                        optional()
                        steps { throw AssertionError("boom in steps") }
                    }
                    step("05", "Next block") {
                        steps { step("01", passed("Step of the next block")) }
                    }
                }
            }
            RecordingReporter.forTest("TEST_ASSERTION")
        }

        assertEquals(ActionStatus.BROKEN, reporter.step("TEST_ASSERTION.01")?.status)
        assertEquals(ActionStatus.BROKEN, reporter.step("TEST_ASSERTION.02")?.status)
        assertEquals(ActionStatus.BROKEN, reporter.step("TEST_ASSERTION.03")?.status)
        assertEquals(ActionStatus.BROKEN, reporter.step("TEST_ASSERTION.04")?.status)
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_ASSERTION.05")?.status)
        assertNull(reporter.step("TEST_ASSERTION.02.01"))
    }

    @Test
    fun assertionErrorStopsARequiredStepAndDoesNotStopAnOptionalOne() {
        val reporter = withReporter {
            testBuilder("TEST_ASSERTION_REQUIRED") {
                steps {
                    step("01", "Optional block") {
                        optional()
                        throw AssertionError("boom")
                    }
                    step("02", "Required block") {
                        throw AssertionError("boom")
                    }
                    step("03", "Skipped block") { }
                }
            }
            RecordingReporter.forTest("TEST_ASSERTION_REQUIRED")
        }

        assertEquals(listOf("TEST_ASSERTION_REQUIRED.01", "TEST_ASSERTION_REQUIRED.02"), reporter.paths())
        assertEquals(ActionStatus.BROKEN, reporter.step("TEST_ASSERTION_REQUIRED.01")?.status)
        assertEquals(ActionStatus.BROKEN, reporter.step("TEST_ASSERTION_REQUIRED.02")?.status)
        assertNull(reporter.step("TEST_ASSERTION_REQUIRED.03"))
    }

    @Test
    fun interruptedExceptionRestoresTheInterruptFlag() {
        val reporter = withReporter {
            testBuilder("TEST_INTERRUPT") {
                steps {
                    step("01", "Block") {
                        optional()
                        throw InterruptedException("the thread is interrupted")
                    }
                }
            }
            RecordingReporter.forTest("TEST_INTERRUPT")
        }

        try {
            assertTrue(Thread.currentThread().isInterrupted, "The interrupt flag must be restored")
        } finally {
            Thread.interrupted()
        }
        assertEquals(ActionStatus.BROKEN, reporter.step("TEST_INTERRUPT.01")?.status)
    }

    @Test
    fun virtualMachineErrorIsNotCaught() {
        assertCriticalErrorIsNotCaught(StackOverflowError("the stack is over"))
        assertCriticalErrorIsNotCaught(TestVirtualMachineError("the virtual machine failed"))
    }

    @Test
    fun linkageErrorIsNotCaught() {
        assertCriticalErrorIsNotCaught(LinkageError("the linkage failed"))
    }

    @Test
    @Suppress("DEPRECATION")
    fun threadDeathIsNotCaught() {
        assertCriticalErrorIsNotCaught(ThreadDeath())
    }

    @Test
    fun errorOutsideAStepIsNotCaught() {
        assertFailsWith<IllegalStateException> {
            withReporter {
                testBuilder("TEST_OUTSIDE") {
                    steps {
                        step("01", passed("Passing step"))
                        throw IllegalStateException("error in the code of the test")
                    }
                    after {
                        step("01_after", passed("Cleanup"))
                    }
                }
            }
        }
    }

    @Test
    fun topLevelStepErrorIsSwallowedByTheWorkerOfTheRun() {
        withReporterConfig {
            runInWorkerThread(TopLevelStepErrorScenario::class.java)
            val reporter = RecordingReporter.forTest("TEST_TOP")

            assertEquals(listOf("TEST_TOP.01"), reporter.paths())
            assertEquals(ActionStatus.BROKEN, reporter.step("TEST_TOP.01")?.status)
            assertTrue(reporter.closed, "The session of the reporters must be closed")
            assertNull(ValueStorage.getValue("key"), "The storage of the test must be cleared")
        }
    }

    @Test
    fun topLevelStepOutsideABlockIsSwallowedByTheWorkerOfTheRun() {
        withReporterConfig {
            runInWorkerThread(TopLevelStepOutsideBlockScenario::class.java)
            val reporter = RecordingReporter.forTest("TEST_TOP_OUTSIDE")

            assertEquals(listOf("TEST_TOP_OUTSIDE.01"), reporter.paths())
            assertEquals(ActionStatus.BROKEN, reporter.step("TEST_TOP_OUTSIDE.01")?.status)
            assertNull(reporter.step("TEST_TOP_OUTSIDE.02"))
            assertTrue(reporter.closed, "The session of the reporters must be closed")
        }
    }

    @Test
    fun errorInInitBeforeTheStepsAbortsTheTest() {
        withReporterConfig {
            val error = assertFailsWith<InvocationTargetException> {
                runInWorkerThread(InitErrorBeforeStepsScenario::class.java)
            }
            assertTrue(
                error.cause is IllegalStateException,
                "The error of init must leave the scenario: ${error.cause}"
            )
            assertTrue(RecordingReporter.forTest("TEST_INIT").closed, "The session of the reporters must be closed")
        }
    }

    @Test
    fun errorInInitBetweenTheBlocksAbortsTheTest() {
        withReporterConfig {
            val error = assertFailsWith<InvocationTargetException> {
                runInWorkerThread(InitErrorBetweenBlocksScenario::class.java)
            }
            assertTrue(
                error.cause is IllegalStateException,
                "The error of init must leave the scenario: ${error.cause}"
            )
            val reporter = RecordingReporter.forTest("TEST_BETWEEN")
            assertEquals(listOf("TEST_BETWEEN.01"), reporter.paths())
            assertTrue(reporter.closed, "The session of the reporters must be closed")
        }
    }

    private fun assertCriticalErrorIsNotCaught(error: Throwable) {
        val reporter = withReporter {
            assertFailsWith<Throwable> {
                testBuilder("TEST_CRITICAL") {
                    steps {
                        step("01", "Block") {
                            throw error
                        }
                    }
                }
            }
            RecordingReporter.forTest("TEST_CRITICAL")
        }

        assertTrue(reporter.steps.isEmpty(), "The step of a critical error must not be reported: ${reporter.steps}")
    }

    /**
     * Runs a scenario through the worker of the run: the worker creates the session of the reporters,
     * constructs the scenario and closes the session in `finally`. An error that leaves the scenario
     * is thrown to the caller, as the worker does.
     */
    private fun runInWorkerThread(scenarioClass: Class<*>) {
        val workerClass = Class.forName("WorkerThread")
        val worker = workerClass.getConstructor(String::class.java).newInstance(scenarioClass.name) as Runnable
        worker.run()
    }
}

/** An error of the virtual machine that the test creates itself. */
private class TestVirtualMachineError(message: String) : VirtualMachineError(message)
