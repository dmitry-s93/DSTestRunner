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

import main
import storage.SessionParametersStorage
import kotlin.reflect.KClass
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Checks the run of the suite from the entry point of the runner: the lines of the summary of the
 * suite and the number of the tests of the session.
 *
 * The run uses the configuration resource `suite_summary_configuration.json`, whose test list holds
 * one started test, one test that the filter leaves out and one disabled test.
 */
class SuiteSummaryTest {
    @AfterTest
    fun restoreState() {
        Thread.interrupted()
        SessionParametersStorage.testCount = 0
    }

    @Test
    fun runPrintsTheSummaryAndCountsTheStartedTests() {
        val output = captureOutput {
            main(arrayOf("-configuration=suite_summary_configuration.json", "-tags=smoke"))
        }

        assertTrue(
            output.contains("Tests to run: 1 (total: 3, filtered out: 1, disabled: 1)"),
            "The summary must count the started, the filtered and the disabled tests: $output"
        )
        assertTrue(
            output.contains("Disabled tests (1):"),
            "The summary must name the number of the disabled tests: $output"
        )
        assertTrue(
            output.contains("- TEST_SUMMARY_DISABLED: Waiting for the fix of the defect"),
            "The list must name the identifier and the reason of the disabled test: $output"
        )
        assertTrue(
            output.contains("Finished all threads"),
            "The run must wait for the workers and finish: $output"
        )
        assertEquals(1, SessionParametersStorage.testCount, "The session counts the started tests")
    }
}

/** The list of the tests of the run: one started, one filtered out and one disabled test. */
class SuiteSummaryTestList : TestList {
    override fun getTestList(): List<KClass<out TestBuilder>> = listOf(
        SuiteSummaryStarted::class,
        SuiteSummaryFiltered::class,
        SuiteSummaryDisabled::class
    )
}

/** The test that the filter of the run selects. */
@TestCase(id = "TEST_SUMMARY_STARTED", name = "Started test")
@TestSuite("Section", "Subsection")
@TestTags("smoke")
class SuiteSummaryStarted : TestBuilder() {
    override fun execute() = Unit
}

/** The test that the filter of the run leaves out. */
@TestCase(id = "TEST_SUMMARY_FILTERED", name = "Filtered test")
@TestSuite("OtherSection")
@TestTags("other")
class SuiteSummaryFiltered : TestBuilder() {
    override fun execute() = Unit
}

/** The disabled test that the filter of the run selects. */
@DisabledTest(reason = "Waiting for the fix of the defect")
@TestCase(id = "TEST_SUMMARY_DISABLED", name = "Disabled test")
@TestTags("smoke")
class SuiteSummaryDisabled : TestBuilder() {
    override fun execute() = Unit
}
