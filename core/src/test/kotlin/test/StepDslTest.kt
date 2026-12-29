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
import logger.LogLevel
import logger.Logger
import reporter.allure.AllureReporter
import storage.ValueStorage
import kotlin.reflect.KFunction
import kotlin.reflect.full.declaredFunctions
import kotlin.reflect.full.findAnnotation
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Checks the DSL of the steps: the optionality passed to `step(...)`, the nested steps called in
 * the body of a composite step without the `steps` block, the deprecated `optional()` in its two
 * allowed positions and the warning of its forbidden positions.
 */
@Suppress("DEPRECATION")
class StepDslTest {
    private val level: LogLevel = Logger.level

    @AfterTest
    fun restoreState() {
        Thread.interrupted()
        ValueStorage.clear()
        Logger.level = level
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

    // --- Nested steps without the steps block ---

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

    // --- Deprecated optional() in its allowed positions ---

    @Test
    fun legacyOptionalInTheBodyOfACompositeStepAppliesToThatStep() {
        val reporter = withReporter {
            testBuilder("TEST_LEGACY_BODY") {
                step("01", "Optional block") {
                    optional()
                    step("01", actionData(ActionStatus.FAILED, "Failing child"))
                }
                step("02", passed("After the optional block"))
            }
            RecordingReporter.forTest("TEST_LEGACY_BODY")
        }

        assertEquals(
            listOf("TEST_LEGACY_BODY.01.01", "TEST_LEGACY_BODY.01", "TEST_LEGACY_BODY.02"),
            reporter.paths()
        )
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_LEGACY_BODY.01")?.status)
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_LEGACY_BODY.02")?.status)
    }

    @Test
    fun legacyOptionalInTheBlockOfAnActionAppliesToTheAtomicStep() {
        val reporter = withReporter {
            testBuilder("TEST_LEGACY_ACTION") {
                step("01", testAction(ActionStatus.FAILED, "Optional failing") { optional() })
                step("02", passed("After the optional step"))
            }
            RecordingReporter.forTest("TEST_LEGACY_ACTION")
        }

        assertEquals(listOf("TEST_LEGACY_ACTION.01", "TEST_LEGACY_ACTION.02"), reporter.paths())
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_LEGACY_ACTION.01")?.status)
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_LEGACY_ACTION.02")?.status)
    }

    @Test
    fun legacyOptionalAppliesToTheCurrentCompositeStepOnly() {
        val reporter = withReporter {
            testBuilder("TEST_LEGACY_NEIGHBOUR") {
                step("01", "Optional block") {
                    optional()
                    step("01", passed("Passing child"))
                }
                step("02", "Required block") {
                    step("01", actionData(ActionStatus.FAILED, "Failing child"))
                }
                step("03", passed("Skipped step"))
            }
            RecordingReporter.forTest("TEST_LEGACY_NEIGHBOUR")
        }

        assertEquals(
            listOf("TEST_LEGACY_NEIGHBOUR.01.01", "TEST_LEGACY_NEIGHBOUR.01", "TEST_LEGACY_NEIGHBOUR.02.01", "TEST_LEGACY_NEIGHBOUR.02"),
            reporter.paths()
        )
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_LEGACY_NEIGHBOUR.01")?.status)
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_LEGACY_NEIGHBOUR.02")?.status)
        assertNull(reporter.step("TEST_LEGACY_NEIGHBOUR.03"))
    }

    @Test
    fun repeatedLegacyOptionalGivesTheSameResultAsASingleCall() {
        val reporter = withReporter {
            testBuilder("TEST_LEGACY_REPEAT") {
                step("01", "Optional block") {
                    optional()
                    optional()
                    step("01", actionData(ActionStatus.FAILED, "Failing child"))
                }
                step("02", passed("After the optional block"))
            }
            RecordingReporter.forTest("TEST_LEGACY_REPEAT")
        }

        assertEquals(
            listOf("TEST_LEGACY_REPEAT.01.01", "TEST_LEGACY_REPEAT.01", "TEST_LEGACY_REPEAT.02"),
            reporter.paths()
        )
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_LEGACY_REPEAT.01")?.status)
    }

    // --- Deprecated optional() in its forbidden positions ---

    @Test
    fun legacyOptionalOutsideAStepDoesNotMakeTheNextStepOptional() {
        lateinit var reporter: RecordingReporter
        val output = captureOutput {
            reporter = withReporter {
                testBuilder("TEST_LEGACY_OUTSIDE") {
                    optional()
                    step("01", actionData(ActionStatus.FAILED, "Required failing"))
                    step("02", passed("Skipped step"))
                }
                RecordingReporter.forTest("TEST_LEGACY_OUTSIDE")
            }
        }

        assertEquals(listOf("TEST_LEGACY_OUTSIDE.01"), reporter.paths())
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_LEGACY_OUTSIDE.01")?.status)
        assertNull(reporter.step("TEST_LEGACY_OUTSIDE.02"))
        assertTrue(
            output.contains("WARN") && output.contains("optional()"),
            "The ignored call must write a warning: $output"
        )
    }

    @Test
    fun legacyOptionalInTheStepsBlockDoesNotMakeTheNextStepOptional() {
        lateinit var reporter: RecordingReporter
        val output = captureOutput {
            reporter = withReporter {
                testBuilder("TEST_LEGACY_IN_STEPS") {
                    steps {
                        optional()
                        step("01", actionData(ActionStatus.FAILED, "Required failing"))
                        step("02", passed("Skipped step"))
                    }
                }
                RecordingReporter.forTest("TEST_LEGACY_IN_STEPS")
            }
        }

        assertEquals(listOf("TEST_LEGACY_IN_STEPS.01"), reporter.paths())
        assertTrue(
            output.contains("WARN") && output.contains("optional()"),
            "The ignored call must write a warning: $output"
        )
    }

    @Test
    fun legacyOptionalInsideIfDoesNotMakeTheNextStepOptional() {
        lateinit var reporter: RecordingReporter
        val output = captureOutput {
            reporter = withReporter {
                testBuilder("TEST_LEGACY_IN_IF") {
                    if (true) {
                        optional()
                    }
                    step("01", actionData(ActionStatus.FAILED, "Required failing"))
                    step("02", passed("Skipped step"))
                }
                RecordingReporter.forTest("TEST_LEGACY_IN_IF")
            }
        }

        assertEquals(listOf("TEST_LEGACY_IN_IF.01"), reporter.paths())
        assertTrue(
            output.contains("WARN") && output.contains("optional()"),
            "The ignored call must write a warning: $output"
        )
    }

    @Test
    fun legacyOptionalBeforeTheStepInsideTheHelperDoesNotMakeTheStepOptional() {
        lateinit var reporter: RecordingReporter
        val output = captureOutput {
            reporter = withReporter {
                testBuilder("TEST_LEGACY_HELPER") {
                    optionalBeforeStep(this, "01")
                    step("02", passed("Skipped step"))
                }
                RecordingReporter.forTest("TEST_LEGACY_HELPER")
            }
        }

        assertEquals(listOf("TEST_LEGACY_HELPER.01"), reporter.paths())
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_LEGACY_HELPER.01")?.status)
        assertNull(reporter.step("TEST_LEGACY_HELPER.02"))
        assertTrue(
            output.contains("WARN") && output.contains("optional()"),
            "The ignored call must write a warning: $output"
        )
    }

    @Test
    fun legacyOptionalAfterANestedStepWritesAWarningAndDoesNotApply() {
        lateinit var reporter: RecordingReporter
        val output = captureOutput {
            reporter = withReporter {
                testBuilder("TEST_LEGACY_AFTER_CHILD") {
                    step("01", "Block") {
                        step("01", passed("Passing child"))
                        optional()
                        step("02", actionData(ActionStatus.FAILED, "Failing child"))
                        step("03", passed("Skipped child"))
                    }
                    step("02", passed("Skipped step of the test"))
                }
                RecordingReporter.forTest("TEST_LEGACY_AFTER_CHILD")
            }
        }

        assertEquals(
            listOf("TEST_LEGACY_AFTER_CHILD.01.01", "TEST_LEGACY_AFTER_CHILD.01.02", "TEST_LEGACY_AFTER_CHILD.01"),
            reporter.paths()
        )
        assertEquals(ActionStatus.FAILED, reporter.step("TEST_LEGACY_AFTER_CHILD.01")?.status)
        assertNull(reporter.step("TEST_LEGACY_AFTER_CHILD.01.03"))
        assertNull(reporter.step("TEST_LEGACY_AFTER_CHILD.02"))
        assertTrue(
            output.contains("WARN") && output.contains("TEST_LEGACY_AFTER_CHILD.01"),
            "The warning must name the path of the step: $output"
        )
    }

    @Test
    fun legacyOptionalAfterANestedStepDoesNotThrow() {
        val reporter = withReporter {
            testBuilder("TEST_LEGACY_NO_THROW") {
                step("01", "Block") {
                    step("01", passed("Passing child"))
                    optional()
                }
            }
            RecordingReporter.forTest("TEST_LEGACY_NO_THROW")
        }

        assertEquals(ActionStatus.PASSED, reporter.step("TEST_LEGACY_NO_THROW.01")?.status)
    }

    @Test
    fun legacyOptionalInTheBlockOfAHookWritesAWarningAndDoesNotApply() {
        lateinit var reporter: RecordingReporter
        val output = captureOutput {
            reporter = withReporter {
                testBuilder("TEST_LEGACY_HOOK") {
                    before {
                        optional()
                        step("01_before", passed("Passing step of before"))
                    }
                    step("01", passed("Step of the test"))
                }
                RecordingReporter.forTest("TEST_LEGACY_HOOK")
            }
        }

        assertEquals(listOf("TEST_LEGACY_HOOK.01"), reporter.paths())
        assertTrue(
            output.contains("WARN") && output.contains("optional()"),
            "The ignored call must write a warning: $output"
        )
    }

    // --- The receiver of the lambdas ---

    @Test
    fun receiverOfTheLambdaOfAStepIsTheTestItself() {
        val reporter = withReporter {
            ReceiverTestBuilder("TEST_RECEIVER_STEP") {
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
    fun allureIsForbiddenInsideAStepOrAHookByTheStepScope() {
        assertForbidden(StepScope::class.declaredFunctions, "allure")
    }

    @Test
    fun stepsAreForbiddenInsideTheBlockOfAllure() {
        val stepFunctions = TestBuilder::class.declaredFunctions.filter { it.name == "step" }
        val allureSteps = stepFunctions.filter { function ->
            function.parameters.any { it.type.classifier == AllureReporter::class }
        }
        assertEquals(2, allureSteps.size, "The block of allure must forbid both forms of step: $stepFunctions")
        allureSteps.forEach { function ->
            val annotation = assertNotNull(
                function.findAnnotation<Deprecated>(),
                "The step of the block of allure must be deprecated: $function"
            )
            assertEquals(DeprecationLevel.ERROR, annotation.level, "The step must not compile: $function")
            assertTrue(annotation.message.isNotBlank(), "The message must name the reason: $function")
        }
    }

    @Test
    fun stepsAndOptionalAreDeprecatedWithAReplacement() {
        val steps = assertNotNull(
            StepScope::class.declaredFunctions.firstOrNull { it.name == "steps" },
            "The steps block must be declared by the scope"
        )
        val stepsAnnotation = assertNotNull(steps.findAnnotation<Deprecated>())
        assertTrue(stepsAnnotation.message.isNotBlank(), "The message of steps must not be empty")
        assertEquals("run function()", stepsAnnotation.replaceWith?.expression, "The replacement of steps")
        assertEquals(DeprecationLevel.WARNING, stepsAnnotation.level, "The steps block must still compile")

        val optional = assertNotNull(
            StepScope::class.declaredFunctions.firstOrNull { it.name == "optional" },
            "The optional call must be declared by the scope"
        )
        val optionalAnnotation = assertNotNull(optional.findAnnotation<Deprecated>())
        assertTrue(
            optionalAnnotation.message.contains("optional"),
            "The message of optional must name the parameter: ${optionalAnnotation.message}"
        )
        assertEquals("", optionalAnnotation.replaceWith?.expression, "The replacement of optional")
        assertEquals(DeprecationLevel.WARNING, optionalAnnotation.level, "The optional call must still compile")
    }

    @Test
    fun membersOfTheTestAreReachableInsideTheLambdas() {
        val reporter = withReporter {
            MembersTestBuilder()
            RecordingReporter.forTest("TEST_RECEIVER_MEMBERS")
        }

        assertEquals("Name from the test", reporter.step("TEST_RECEIVER_MEMBERS.01.01")?.name)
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

/** Calls the deprecated `optional()` before the step of the test, as a defective helper does. */
@Suppress("DEPRECATION")
private fun optionalBeforeStep(test: TestBuilder, id: String) {
    test.optional()
    test.step(id, actionData(ActionStatus.FAILED, "Required failing"))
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
private class MembersTestBuilder : TestBuilder("TEST_RECEIVER_MEMBERS", "Members of the test") {
    private fun helperName(): String = "Name from the test"

    init {
        step("01", "Block") {
            step("01", passed(helperName()))
        }
    }
}

/** A test whose scenario is given by the constructor, so the test can check `this`. */
private class ReceiverTestBuilder(id: String, scenario: TestBuilder.() -> Unit) : TestBuilder(id, "Test $id") {
    init {
        scenario()
    }
}
