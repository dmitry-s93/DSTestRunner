/* Copyright 2027 DSTestRunner Contributors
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

import logger.LogLevel
import logger.Logger
import prepareSuite
import storage.SessionParametersStorage
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.util.concurrent.atomic.AtomicInteger
import kotlin.reflect.KClass
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Checks the preparation of the suite of the run: the reading of the annotations before the tests
 * are created, the fail-fast validation of the whole list, the filters by the metadata, the
 * separation of the disabled tests, the summary of the suite and the number of the tests of the
 * session.
 *
 * The classes of the tests of this file count the instances created: a class that the run leaves out
 * is never created, so the counter of its class stays zero.
 */
class SuitePreparationTest {
    private val previousLevel: LogLevel = Logger.level

    @AfterTest
    fun restoreState() {
        Thread.interrupted()
        Logger.level = previousLevel
        SessionParametersStorage.testCount = 0
        TaggedCase.created.set(0)
        DisabledCase.created.set(0)
    }

    // --- The annotations are read before the tests are created ---

    @Test
    fun disabledTestIsNotCreated() {
        val plan = prepare(listOf(DisabledCase::class), mapOf())

        assertEquals(0, plan.size, "A disabled test must not be started")
        assertEquals(0, DisabledCase.created.get(), "A disabled test must not be created")
    }

    @Test
    fun filteredTestIsNotCreated() {
        val plan = prepare(listOf(TaggedCase::class), mapOf("-tags" to "no-such-tag"))

        assertEquals(0, plan.size, "A filtered test must not be started")
        assertEquals(0, TaggedCase.created.get(), "A filtered test must not be created")
    }

    @Test
    fun testFilteredBySuiteIsNotCreated() {
        val plan = prepare(listOf(TaggedCase::class), mapOf("-suite" to "OtherSection"))

        assertEquals(0, plan.size, "A filtered test must not be started")
        assertEquals(0, TaggedCase.created.get(), "A filtered test must not be created")
    }

    @Test
    fun testFilteredByIdIsNotCreated() {
        val plan = prepare(listOf(TaggedCase::class), mapOf("-id" to "NO_SUCH_ID"))

        assertEquals(0, plan.size, "A filtered test must not be started")
        assertEquals(0, TaggedCase.created.get(), "A filtered test must not be created")
    }

    @Test
    fun testLeftOutByTheArgumentTestsIsNotCreated() {
        val plan = prepare(listOf(TaggedCase::class, OtherTaggedCase::class), mapOf("-tests" to "OtherTaggedCase"))

        assertEquals(listOf(OtherTaggedCase::class), plan)
        assertEquals(0, TaggedCase.created.get(), "A test left out by -tests must not be created")
    }

    @Test
    fun startedTestIsNotCreatedBeforeTheWorker() {
        val plan = prepare(listOf(DisabledCase::class, TaggedCase::class), mapOf())

        assertEquals(listOf(TaggedCase::class), plan)
        assertEquals(0, TaggedCase.created.get(), "The preparation of the suite creates no test")
    }

    @Test
    fun disabledTestLeavesNoEventInTheReceiver() {
        val plan = prepare(listOf(DisabledCase::class, TaggedCase::class), mapOf())

        val reportedIds = withReporter {
            plan.forEach { testClass ->
                val worker = Class.forName("WorkerThread")
                    .getConstructor(String::class.java)
                    .newInstance(testClass.qualifiedName) as Runnable
                worker.run()
            }
            RecordingReporter.instances.keys.toList()
        }

        assertEquals(0, DisabledCase.created.get(), "A disabled test must not be created")
        assertEquals(listOf("TEST_TAGGED"), reportedIds, "Only the started test must report itself")
    }

    // --- The validation of the whole list ---

    @Test
    fun classWithoutTestCaseFailsTheRun() {
        assertValidationFails(listOf(NoTestCaseCase::class))
    }

    @Test
    fun blankIdentifierFailsTheRun() {
        assertValidationFails(listOf(BlankIdCase::class))
    }

    @Test
    fun blankNameFailsTheRun() {
        assertValidationFails(listOf(BlankNameCase::class))
    }

    @Test
    fun blankDisabledReasonFailsTheRun() {
        assertValidationFails(listOf(BlankDisabledReasonCase::class))
    }

    @Test
    fun blankSuiteLevelFailsTheRun() {
        assertValidationFails(listOf(BlankSuiteLevelCase::class))
    }

    @Test
    fun blankTagFailsTheRun() {
        assertValidationFails(listOf(BlankTagCase::class))
    }

    @Test
    fun duplicateIdentifierFailsTheRun() {
        assertValidationFails(listOf(DuplicateIdCaseA::class, DuplicateIdCaseB::class))
    }

    @Test
    fun suiteOfElevenLevelsFailsTheRun() {
        assertValidationFails(listOf(ElevenLevelsCase::class))
    }

    @Test
    fun suiteOfTenLevelsPassesTheValidation() {
        val plan = prepare(listOf(TenLevelsCase::class), mapOf())

        assertEquals(listOf(TenLevelsCase::class), plan)
    }

    @Test
    fun missingOptionalAnnotationsPassTheValidation() {
        val plan = prepare(listOf(MinimalCase::class), mapOf())

        assertEquals(listOf(MinimalCase::class), plan)
    }

    // --- The validation runs on the whole list, before the arguments of the run ---

    @Test
    fun validationRunsBeforeTheArgumentTests() {
        val error = assertFailsWith<IllegalStateException> {
            prepare(listOf(BlankIdCase::class, TaggedCase::class), mapOf("-tests" to "TaggedCase"))
        }
        assertTrue(
            error.message!!.contains("blank identifier"),
            "The validation must name the broken metadata: ${error.message}"
        )
        assertEquals(0, TaggedCase.created.get(), "A failed validation creates no test")
    }

    @Test
    fun validationRunsBeforeTheMetadataFilters() {
        val error = assertFailsWith<IllegalStateException> {
            prepare(listOf(BlankIdCase::class, TaggedCase::class), mapOf("-tags" to "no-such-tag"))
        }
        assertTrue(
            error.message!!.contains("blank identifier"),
            "The validation must name the broken metadata: ${error.message}"
        )
    }

    // --- The filters by the metadata ---

    @Test
    fun tagsFilterSelectsTheTest() {
        val plan = prepare(listOf(TaggedCase::class, OtherTaggedCase::class), mapOf("-tags" to "smoke"))

        assertEquals(listOf(TaggedCase::class), plan)
    }

    @Test
    fun tagsFilterIgnoresTheCase() {
        val plan = prepare(listOf(TaggedCase::class), mapOf("-tags" to "SMOKE"))

        assertEquals(listOf(TaggedCase::class), plan)
    }

    @Test
    fun tagsFilterJoinsTheValuesByOr() {
        val plan = prepare(
            listOf(TaggedCase::class, OtherTaggedCase::class),
            mapOf("-tags" to "smoke,other")
        )

        assertEquals(listOf(TaggedCase::class, OtherTaggedCase::class), plan)
    }

    @Test
    fun suiteFilterSelectsThePrefix() {
        val plan = prepare(
            listOf(TaggedCase::class, OtherTaggedCase::class),
            mapOf("-suite" to "Section/Subsection")
        )

        assertEquals(listOf(TaggedCase::class), plan)
    }

    @Test
    fun suiteFilterMatchesTheShorterArgumentAsAPrefixOfTheLevels() {
        val plan = prepare(
            listOf(TaggedCase::class, OtherTaggedCase::class),
            mapOf("-suite" to "Section")
        )

        assertEquals(listOf(TaggedCase::class), plan)
    }

    @Test
    fun suiteFilterMatchesTheLevelsExactly() {
        val plan = prepare(listOf(TaggedCase::class, OtherTaggedCase::class), mapOf("-suite" to "section"))

        assertTrue(plan.isEmpty(), "The levels of a suite match with the case: $plan")
    }

    @Test
    fun suiteFilterDoesNotMatchAPartialLevel() {
        val plan = prepare(listOf(TaggedCase::class), mapOf("-suite" to "Sec"))

        assertTrue(plan.isEmpty(), "The levels of a suite match by the whole level: $plan")
    }

    @Test
    fun suiteFilterJoinsTheValuesByOr() {
        val plan = prepare(
            listOf(TaggedCase::class, OtherTaggedCase::class),
            mapOf("-suite" to "OtherSection/Subsection")
        )

        assertEquals(listOf(OtherTaggedCase::class), plan)
    }

    @Test
    fun idFilterSelectsTheTest() {
        val plan = prepare(listOf(TaggedCase::class, OtherTaggedCase::class), mapOf("-id" to "TEST_TAGGED"))

        assertEquals(listOf(TaggedCase::class), plan)
    }

    @Test
    fun idFilterMatchesTheWholeIdentifier() {
        val plan = prepare(listOf(TaggedCase::class), mapOf("-id" to "TEST_TAG"))

        assertTrue(plan.isEmpty(), "The identifier matches exactly: $plan")
    }

    @Test
    fun argumentsAreJoinedByAnd() {
        val plan = prepare(
            listOf(TaggedCase::class, OtherTaggedCase::class),
            mapOf("-tags" to "smoke,other", "-suite" to "OtherSection", "-id" to "TEST_OTHER")
        )

        assertEquals(listOf(OtherTaggedCase::class), plan)
    }

    @Test
    fun emptyFilterResultIsNotAnError() {
        val plan = prepare(listOf(TaggedCase::class), mapOf("-id" to "NO_SUCH_ID"))

        assertTrue(plan.isEmpty(), "An empty result of the filters is not an error: $plan")
    }

    @Test
    fun argumentsOfTheRunAreAppliedInTheOrder() {
        val plan = prepare(
            listOf(TaggedCase::class, OtherTaggedCase::class, DisabledCase::class),
            mapOf("-tests" to "TaggedCase,OtherTaggedCase,DisabledCase", "-tags" to "smoke,other")
        )

        assertEquals(listOf(TaggedCase::class, OtherTaggedCase::class), plan)
    }

    @Test
    fun disabledTestThatPassesTheFiltersIsNotStarted() {
        val plan = prepare(listOf(DisabledCase::class), mapOf("-tags" to "smoke"))

        assertTrue(plan.isEmpty(), "A disabled test is not started: $plan")
        assertEquals(0, DisabledCase.created.get(), "A disabled test is not created")
    }

    @Test
    fun theOrderIsTestsThenFiltersThenDisabled() {
        val output = captureLog {
            prepare(
                listOf(TaggedCase::class, OtherTaggedCase::class, DisabledCase::class),
                mapOf("-tests" to "TaggedCase,DisabledCase", "-tags" to "smoke")
            )
        }

        assertTrue(
            output.contains("Tests to run: 1 (total: 2, filtered out: 0, disabled: 1)"),
            "The order is -tests, then the filters, then the disabled tests: $output"
        )
        assertEquals(0, DisabledCase.created.get(), "A disabled test is not created")
    }

    @Test
    fun disabledTestThatTheFiltersLeaveOutIsNotReportedAsDisabled() {
        val output = captureLog {
            prepare(listOf(DisabledCase::class), mapOf("-tags" to "no-such-tag"))
        }

        assertTrue(
            output.contains("Tests to run: 0 (total: 1, filtered out: 1, disabled: 0)"),
            "A disabled test that the filters left out is filtered out: $output"
        )
        assertTrue(
            !output.contains("Disabled tests"),
            "A test that the filters left out is not listed as disabled: $output"
        )
    }

    @Test
    fun disabledTestThatTheArgumentTestsLeaveOutIsNotCounted() {
        val output = captureLog {
            prepare(listOf(DisabledCase::class, TaggedCase::class), mapOf("-tests" to "TaggedCase"))
        }

        assertTrue(
            output.contains("Tests to run: 1 (total: 1, filtered out: 0, disabled: 0)"),
            "The disabled test left out by -tests is not in the summary: $output"
        )
    }

    // --- The summary of the suite ---

    @Test
    fun summaryCountsTheStartedFilteredAndDisabledTests() {
        val output = captureLog {
            prepare(
                listOf(TaggedCase::class, OtherTaggedCase::class, DisabledCase::class),
                mapOf("-tags" to "smoke")
            )
        }

        assertTrue(
            output.contains("Tests to run: 1 (total: 3, filtered out: 1, disabled: 1)"),
            "The summary must count the tests: $output"
        )
        assertTrue(
            output.contains("Disabled tests (1):"),
            "The summary must name the number of the disabled tests: $output"
        )
        assertTrue(
            output.contains("- TEST_DISABLED: Waiting for the fix of the defect"),
            "The list must name the identifier and the reason: $output"
        )
    }

    @Test
    fun summaryWithoutDisabledTestsHasNoListOfDisabled() {
        val output = captureLog {
            prepare(listOf(TaggedCase::class), mapOf())
        }

        assertTrue(
            output.contains("Tests to run: 1 (total: 1, filtered out: 0, disabled: 0)"),
            "The summary must count the tests: $output"
        )
        assertTrue(
            !output.contains("Disabled tests"),
            "A run without the disabled tests has no list of them: $output"
        )
    }

    // --- The number of the tests of the session ---

    @Test
    fun testCountIsTheNumberOfTheTestsToRun() {
        prepare(
            listOf(TaggedCase::class, OtherTaggedCase::class, DisabledCase::class),
            mapOf("-tags" to "smoke")
        )

        assertEquals(1, SessionParametersStorage.testCount, "The session counts the tests that start")
    }

    @Test
    fun testCountOfAnEmptySuiteIsZero() {
        prepare(listOf(TaggedCase::class), mapOf("-id" to "NO_SUCH_ID"))

        assertEquals(0, SessionParametersStorage.testCount, "A run without the tests counts zero")
    }

    // --- Support ---

    /** Runs the preparation of the suite with the given arguments of the run. */
    private fun prepare(
        testList: List<KClass<out TestBuilder>>,
        args: Map<String, String>
    ): List<KClass<out TestBuilder>> {
        val argsHashMap = HashMap<String, String>(args)
        return prepareSuite(testList, argsHashMap)
    }

    /** Asserts that the list fails the validation of the metadata. */
    private fun assertValidationFails(testList: List<KClass<out TestBuilder>>) {
        assertFailsWith<IllegalStateException> {
            prepare(testList, mapOf())
        }
    }

    /** Runs [block] with the lines of the log captured at the level of the information. */
    private fun captureLog(block: () -> Unit): String {
        val originalOut = System.out
        val captured = ByteArrayOutputStream()
        Logger.level = LogLevel.INFO
        System.setOut(PrintStream(captured, true))
        try {
            block()
        } finally {
            System.setOut(originalOut)
            Logger.level = previousLevel
        }
        return captured.toString()
    }
}

/** A test with the full metadata and a counter of the created instances. */
@TestCase(id = "TEST_TAGGED", name = "Tagged test")
@TestSuite("Section", "Subsection")
@TestTags("smoke")
internal class TaggedCase : TestBuilder() {
    /** Counts the instance when the class is created: the preparation of the suite creates no test. */
    private val instance: Int = created.incrementAndGet()

    override fun execute() {
        step("01", passed("Step of the tagged test"))
    }

    companion object {
        val created: AtomicInteger = AtomicInteger()
    }
}

/** A test with another suite and another tag. */
@TestCase(id = "TEST_OTHER", name = "Other tagged test")
@TestSuite("OtherSection", "Subsection")
@TestTags("other")
private class OtherTaggedCase : TestBuilder() {
    override fun execute() = Unit
}

/** A disabled test with a counter of the created instances. */
@DisabledTest(reason = "Waiting for the fix of the defect")
@TestCase(id = "TEST_DISABLED", name = "Disabled test")
@TestTags("smoke")
internal class DisabledCase : TestBuilder() {
    /** Counts the instance when the class is created: a disabled test is never created. */
    private val instance: Int = created.incrementAndGet()

    override fun execute() = Unit

    companion object {
        val created: AtomicInteger = AtomicInteger()
    }
}

/** A test without the identity annotation. */
private class NoTestCaseCase : TestBuilder() {
    override fun execute() = Unit
}

/** A test with a blank identifier. */
@TestCase(id = " ", name = "Blank identifier")
private class BlankIdCase : TestBuilder() {
    override fun execute() = Unit
}

/** A test with a blank name. */
@TestCase(id = "TEST_BLANK_NAME", name = "  ")
private class BlankNameCase : TestBuilder() {
    override fun execute() = Unit
}

/** A test with a blank reason of the disabled annotation. */
@DisabledTest(reason = " ")
@TestCase(id = "TEST_BLANK_REASON", name = "Blank reason")
private class BlankDisabledReasonCase : TestBuilder() {
    override fun execute() = Unit
}

/** A test with a blank level of the suite. */
@TestSuite("Section", " ")
@TestCase(id = "TEST_BLANK_LEVEL", name = "Blank level")
private class BlankSuiteLevelCase : TestBuilder() {
    override fun execute() = Unit
}

/** A test with a blank tag. */
@TestTags("smoke", "  ")
@TestCase(id = "TEST_BLANK_TAG", name = "Blank tag")
private class BlankTagCase : TestBuilder() {
    override fun execute() = Unit
}

/** The first test with the identifier that the second one repeats. */
@TestCase(id = "TEST_DUPLICATE", name = "Duplicate identifier A")
private class DuplicateIdCaseA : TestBuilder() {
    override fun execute() = Unit
}

/** The second test with the identifier that the first one repeats. */
@TestCase(id = "TEST_DUPLICATE", name = "Duplicate identifier B")
private class DuplicateIdCaseB : TestBuilder() {
    override fun execute() = Unit
}

/** A test with a suite of eleven levels. */
@TestSuite("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11")
@TestCase(id = "TEST_ELEVEN_LEVELS", name = "Eleven levels")
private class ElevenLevelsCase : TestBuilder() {
    override fun execute() = Unit
}

/** A test with a suite of ten levels: the deepest allowed hierarchy. */
@TestSuite("1", "2", "3", "4", "5", "6", "7", "8", "9", "10")
@TestCase(id = "TEST_TEN_LEVELS", name = "Ten levels")
private class TenLevelsCase : TestBuilder() {
    override fun execute() = Unit
}

/** A test with the identity annotation only. */
@TestCase(id = "TEST_MINIMAL_SUITE", name = "Minimal test of the suite")
private class MinimalCase : TestBuilder() {
    override fun execute() = Unit
}
