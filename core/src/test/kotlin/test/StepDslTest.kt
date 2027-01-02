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
import reporter.TestMetadata
import storage.ValueStorage
import kotlin.reflect.KFunction
import kotlin.reflect.full.declaredFunctions
import kotlin.reflect.full.findAnnotation
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Checks the DSL of the steps: the optionality passed to `step(...)`, the nested steps called in
 * the body of a composite step, the receiver of the lambdas and the restrictions of the scopes.
 */
class StepDslTest {

    @AfterTest
    fun restoreState() {
        Thread.interrupted()
        ValueStorage.clear()
    }

    // --- Optionality by the parameter of step(...) ---

    @Test
    fun optionalCompositeStepSetByParameterDoesNotStopTheTest() {
        val reporter = withReporter {
            testBuilder("TEST_PARAM_COMPOSITE") {
                step("01", "Optional block", optional = true) {
                    step("01", actionData(ActionStatus.FAILED, "Failing"))
                }
                step("02", passed("After the optional block"))
            }
            RecordingReporter.forTest("TEST_PARAM_COMPOSITE")
        }

        assertEquals(
            listOf("TEST_PARAM_COMPOSITE.01.01", "TEST_PARAM_COMPOSITE.01", "TEST_PARAM_COMPOSITE.02"),
            reporter.paths()
        )
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_PARAM_COMPOSITE.01")?.status)
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_PARAM_COMPOSITE.02")?.status)
    }

    @Test
    fun optionalCompositeStepSetByPositionalParameterDoesNotStopTheTest() {
        val reporter = withReporter {
            testBuilder("TEST_POSITIONAL_COMPOSITE") {
                step("01", "Optional block", true) {
                    throw IllegalStateException("error in the body of the step")
                }
                step("02", passed("After the optional block"))
            }
            RecordingReporter.forTest("TEST_POSITIONAL_COMPOSITE")
        }

        assertEquals(
            listOf("TEST_POSITIONAL_COMPOSITE.01", "TEST_POSITIONAL_COMPOSITE.02"),
            reporter.paths()
        )
        assertEquals(ActionStatus.BROKEN, reporter.step("TEST_POSITIONAL_COMPOSITE.01")?.status)
    }

    @Test
    fun optionalAtomicStepSetByParameterDoesNotStopTheTest() {
        val reporter = withReporter {
            testBuilder("TEST_PARAM_ATOMIC") {
                step("01", actionData(ActionStatus.FAILED, "Failing"), optional = true)
                step("02", passed("After the optional step"))
            }
            RecordingReporter.forTest("TEST_PARAM_ATOMIC")
        }

        assertEquals(listOf("TEST_PARAM_ATOMIC.01", "TEST_PARAM_ATOMIC.02"), reporter.paths())
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_PARAM_ATOMIC.01")?.status)
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_PARAM_ATOMIC.02")?.status)
    }

    @Test
    fun optionalAtomicStepKeepsTheNameOfTheStep() {
        val reporter = withReporter {
            testBuilder("TEST_PARAM_ATOMIC_NAME") {
                step("01", actionData(ActionStatus.FAILED, "Failing"), name = "Custom name", optional = true)
            }
            RecordingReporter.forTest("TEST_PARAM_ATOMIC_NAME")
        }

        assertEquals("Custom name", assertNotNull(reporter.step("TEST_PARAM_ATOMIC_NAME.01")).name)
    }

    @Test
    fun defaultOptionalityOfAStepIsRequired() {
        val reporter = withReporter {
            testBuilder("TEST_DEFAULT_REQUIRED") {
                step("01", "Required block") {
                    step("01", actionData(ActionStatus.FAILED, "Failing"))
                }
                step("02", passed("Skipped step"))
            }
            RecordingReporter.forTest("TEST_DEFAULT_REQUIRED")
        }

        assertEquals(listOf("TEST_DEFAULT_REQUIRED.01.01", "TEST_DEFAULT_REQUIRED.01"), reporter.paths())
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_DEFAULT_REQUIRED.01")?.status)
        assertNull(reporter.step("TEST_DEFAULT_REQUIRED.02"))
    }

    @Test
    fun failedOptionalStepIsReportedAndKeepsTheWorstStatusOfTheTest() {
        val reporter = withReporter {
            testBuilder("TEST_OPTIONAL_STATUS") {
                step("01", "Optional block", optional = true) {
                    step("01", actionData(ActionStatus.FAILED, "Failing"))
                }
                step("02", "Required block") {
                    step("01", actionData(ActionStatus.BROKEN, "Broken"))
                }
            }
            RecordingReporter.forTest("TEST_OPTIONAL_STATUS")
        }

        assertEquals(ActionStatus.FAILED, reporter.step("TEST_OPTIONAL_STATUS.01")?.status)
        assertEquals(ActionStatus.BROKEN, reporter.step("TEST_OPTIONAL_STATUS.02")?.status)
    }

    // --- Nested steps in the body of a composite step ---

    @Test
    fun nestedStepsInTheBodyOfACompositeStepStopTheRestOfTheStep() {
        lateinit var reporter: RecordingReporter
        val output = captureOutput {
            reporter = withReporter {
                testBuilder("TEST_NO_STEPS") {
                    step("01", "Block") {
                        step("01", actionData(ActionStatus.FAILED, "Failing child"))
                        step("02", passed("Skipped child"))
                    }
                    step("02", passed("Skipped step of the test"))
                    after {
                        step("01_after", passed("Cleanup of the test"))
                    }
                }
                RecordingReporter.forTest("TEST_NO_STEPS")
            }
        }

        assertEquals(listOf("TEST_NO_STEPS.01.01", "TEST_NO_STEPS.01"), reporter.paths())
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_NO_STEPS.01")?.status)
        assertNull(reporter.step("TEST_NO_STEPS.01.02"))
        assertNull(reporter.step("TEST_NO_STEPS.02"))
        assertTrue(
            !output.contains("TEST_NO_STEPS.02 "),
            "The step after the failed block must not be executed: $output"
        )
        assertTrue(
            output.contains("TEST_NO_STEPS.01_after"),
            "The block after of the test must be executed: $output"
        )
    }

    @Test
    fun afterOfACompositeStepRunsWhenANestedStepFailed() {
        lateinit var reporter: RecordingReporter
        val output = captureOutput {
            reporter = withReporter {
                testBuilder("TEST_NO_STEPS_AFTER") {
                    step("01", "Block") {
                        step("01", actionData(ActionStatus.FAILED, "Failing child"))
                        step("02", passed("Skipped child"))
                        after {
                            step("01_after", passed("Cleanup of the block"))
                        }
                    }
                }
                RecordingReporter.forTest("TEST_NO_STEPS_AFTER")
            }
        }

        assertEquals(listOf("TEST_NO_STEPS_AFTER.01.01", "TEST_NO_STEPS_AFTER.01"), reporter.paths())
        assertTrue(
            output.contains("TEST_NO_STEPS_AFTER.01.01_after"),
            "The block after of the composite step must be executed: $output"
        )
    }

    @Test
    fun nestedStepsKeepTheFullPathWithoutTheStepsBlock() {
        val reporter = withReporter {
            testBuilder("TEST_NO_STEPS_PATH") {
                step("01", "Level one") {
                    step("02", "Level two") {
                        step("03", passed("Leaf"))
                    }
                }
            }
            RecordingReporter.forTest("TEST_NO_STEPS_PATH")
        }

        assertEquals(
            listOf("TEST_NO_STEPS_PATH.01.02.03", "TEST_NO_STEPS_PATH.01.02", "TEST_NO_STEPS_PATH.01"),
            reporter.paths()
        )
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_NO_STEPS_PATH.01")?.status)
    }

    // --- The receiver of the lambdas ---

    @Test
    fun receiverOfTheLambdaOfAStepIsTheTestItself() {
        val reporter = withReporter {
            val test = ReceiverTestBuilder("TEST_RECEIVER_STEP") {
                step("01", "Block") {
                    if (this === this@ReceiverTestBuilder)
                        step("01", passed("The receiver is the test"))
                }
                before {
                    if (this === this@ReceiverTestBuilder)
                        step("01_before", passed("The receiver of before is the test"))
                }
                after {
                    if (this === this@ReceiverTestBuilder)
                        step("01_after", passed("The receiver of after is the test"))
                }
            }
            test.run()
            RecordingReporter.forTest("TEST_RECEIVER_STEP")
        }

        assertEquals(listOf("TEST_RECEIVER_STEP.01.01", "TEST_RECEIVER_STEP.01"), reporter.paths())
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_RECEIVER_STEP.01.01")?.status)
    }

    @Test
    fun receiverOfTheLambdaOfAStepCanBeCastToTestBuilder() {
        val reporter = withReporter {
            testBuilder("TEST_RECEIVER_CAST") {
                step("01", "Block") {
                    with(this as TestBuilder) {
                        step("01", passed("Child of the cast"))
                    }
                }
            }
            RecordingReporter.forTest("TEST_RECEIVER_CAST")
        }

        assertEquals(listOf("TEST_RECEIVER_CAST.01.01", "TEST_RECEIVER_CAST.01"), reporter.paths())
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_RECEIVER_CAST.01.01")?.status)
    }

    @Test
    fun helperWithTheParentParameterWorksInsideTheLambdas() {
        val reporter = withReporter {
            testBuilder("TEST_RECEIVER_HELPER") {
                step("01", "Block") {
                    nestedHelper(this, "01")
                }
            }
            RecordingReporter.forTest("TEST_RECEIVER_HELPER")
        }

        assertEquals(listOf("TEST_RECEIVER_HELPER.01.01", "TEST_RECEIVER_HELPER.01"), reporter.paths())
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_RECEIVER_HELPER.01.01")?.status)
    }

    @Test
    fun extensionHelperOfTestBuilderWorksInsideTheLambdas() {
        val reporter = withReporter {
            testBuilder("TEST_RECEIVER_EXTENSION") {
                step("01", "Block") {
                    extensionHelper("01")
                }
            }
            RecordingReporter.forTest("TEST_RECEIVER_EXTENSION")
        }

        assertEquals(listOf("TEST_RECEIVER_EXTENSION.01.01", "TEST_RECEIVER_EXTENSION.01"), reporter.paths())
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_RECEIVER_EXTENSION.01.01")?.status)
    }

    // --- Restrictions of the scopes ---

    @Test
    fun nestedHooksAreForbiddenByTheHookScope() {
        assertForbidden(HookScope::class.declaredFunctions, "before")
        assertForbidden(HookScope::class.declaredFunctions, "after")
    }

    @Test
    fun membersOfTheTestAreReachableInsideTheLambdas() {
        val reporter = withReporter {
            MembersTestBuilder().run()
            RecordingReporter.forTest("TEST_RECEIVER_MEMBERS")
        }

        assertEquals("Name from the test", reporter.step("TEST_RECEIVER_MEMBERS.01.01")?.name)
    }

    // --- The phase of the execution of the scenario ---

    @Test
    fun atomicStepBeforeTheStartOfTheRunIsForbidden() {
        val test = scenarioBuilder("TEST_BEFORE_RUN_ATOMIC") {
            step("01", passed("Step"))
        }

        val error = assertFailsWith<IllegalStateException> { test.step("01", passed("Step")) }
        assertTrue(
            error.message!!.contains("override fun execute()"),
            "The message must name execute(): ${error.message}"
        )
    }

    @Test
    fun compositeStepBeforeTheStartOfTheRunIsForbidden() {
        val test = scenarioBuilder("TEST_BEFORE_RUN_COMPOSITE") { }

        val error = assertFailsWith<IllegalStateException> {
            test.step("01", "Block") { }
        }
        assertTrue(
            error.message!!.contains("override fun execute()"),
            "The message must name execute(): ${error.message}"
        )
    }

    @Test
    fun beforeBeforeTheStartOfTheRunIsForbidden() {
        val test = scenarioBuilder("TEST_BEFORE_RUN_BEFORE") { }

        val error = assertFailsWith<IllegalStateException> {
            test.before { step("01", passed("Step")) }
        }
        assertTrue(
            error.message!!.contains("override fun execute()"),
            "The message must name execute(): ${error.message}"
        )
    }

    @Test
    fun afterBeforeTheStartOfTheRunIsForbidden() {
        val test = scenarioBuilder("TEST_BEFORE_RUN_AFTER") { }

        val error = assertFailsWith<IllegalStateException> {
            test.after { step("01", passed("Step")) }
        }
        assertTrue(
            error.message!!.contains("override fun execute()"),
            "The message must name execute(): ${error.message}"
        )
    }

    @Test
    fun atomicStepAfterTheEndOfTheRunIsForbidden() {
        val test = withReporter {
            val test = scenarioBuilder("TEST_AFTER_RUN_ATOMIC") { }
            test.run()
            test
        }

        val error = assertFailsWith<IllegalStateException> { test.step("01", passed("Step")) }
        assertTrue(
            error.message!!.contains("override fun execute()"),
            "The message must name execute(): ${error.message}"
        )
    }

    @Test
    fun compositeStepAfterTheEndOfTheRunIsForbidden() {
        val test = withReporter {
            val test = scenarioBuilder("TEST_AFTER_RUN_COMPOSITE") { }
            test.run()
            test
        }

        val error = assertFailsWith<IllegalStateException> {
            test.step("01", "Block") { }
        }
        assertTrue(
            error.message!!.contains("override fun execute()"),
            "The message must name execute(): ${error.message}"
        )
    }

    @Test
    fun beforeAfterTheEndOfTheRunIsForbidden() {
        val test = withReporter {
            val test = scenarioBuilder("TEST_AFTER_RUN_BEFORE") { }
            test.run()
            test
        }

        val error = assertFailsWith<IllegalStateException> {
            test.before { step("01", passed("Step")) }
        }
        assertTrue(
            error.message!!.contains("override fun execute()"),
            "The message must name execute(): ${error.message}"
        )
    }

    @Test
    fun afterAfterTheEndOfTheRunIsForbidden() {
        val test = withReporter {
            val test = scenarioBuilder("TEST_AFTER_RUN_AFTER") { }
            test.run()
            test
        }

        val error = assertFailsWith<IllegalStateException> {
            test.after { step("01", passed("Step")) }
        }
        assertTrue(
            error.message!!.contains("override fun execute()"),
            "The message must name execute(): ${error.message}"
        )
    }

    @Test
    fun helperCalledDuringCreationIsForbidden() {
        val error = assertFailsWith<IllegalStateException> {
            InitHelperTestBuilder()
        }
        assertTrue(
            error.message!!.contains("override fun execute()"),
            "The message must name execute(): ${error.message}"
        )
    }
}

/** Asserts that the named function of the scope is deprecated with the error level. */
private fun assertForbidden(functions: Collection<KFunction<*>>, name: String) {
    val function = assertNotNull(
        functions.firstOrNull { it.name == name },
        "The scope must declare $name"
    )
    val annotation = assertNotNull(
        function.findAnnotation<Deprecated>(),
        "$name must be deprecated in the narrow scope"
    )
    assertEquals(DeprecationLevel.ERROR, annotation.level, "$name must not compile in the narrow scope")
    assertTrue(annotation.message.isNotBlank(), "The message of $name must not be empty")
}

/** A helper with the `parent: Any` parameter that the tests of the modules use. */
private fun nestedHelper(parent: Any, id: String) {
    with(parent as TestBuilder) {
        step(id, passed("Step of the helper"))
    }
}

/** A helper that extends the test, the shape the documentation describes. */
private fun TestBuilder.extensionHelper(id: String) {
    step(id, passed("Step of the extension helper"))
}

/** A test that calls its own member inside the lambda of a step, as the tests of the modules do. */
@TestCase(id = "TEST_RECEIVER_MEMBERS", name = "Members of the test")
private class MembersTestBuilder : TestBuilder() {
    private fun helperName(): String = "Name from the test"

    override fun execute() {
        step("01", "Block") {
            step("01", passed(helperName()))
        }
    }
}

/** A test whose scenario is given by the constructor, so the test can check `this`. */
private class ReceiverTestBuilder(id: String, private val scenario: TestBuilder.() -> Unit) :
    TestBuilder(TestMetadata(id, "Test $id", emptyList(), emptyList(), ReceiverTestBuilder::class)) {
    override fun execute() {
        scenario()
    }
}

/**
 * A test that calls a helper while its object is being created, before the test starts: the helper
 * comes to the same `step` method and gets the same prohibition.
 */
@TestCase(id = "TEST_INIT_HELPER", name = "Helper during creation")
private class InitHelperTestBuilder : TestBuilder() {
    /** The helper runs in the constructor of the test, before [run] is called. */
    private val helperResult: Unit = initHelper(this)

    override fun execute() = Unit
}

/** A helper that runs a step of the test it is given. */
private fun initHelper(test: TestBuilder) {
    test.step("01", passed("Step of the helper"))
}
