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

import action.ActionStatus
import reporter.ReporterSession
import storage.ValueStorage
import kotlin.reflect.KClass
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Checks the annotations of the metadata of a test and the lifecycle of [TestBuilder]: the shape of
 * the annotations, the reading of the metadata, the run of the scenario in `execute`, the reset of
 * the state at the start of `run` and the prohibition of the steps outside the phase of the
 * execution of the scenario.
 */
class TestAnnotationsTest {
    @AfterTest
    fun restoreState() {
        Thread.interrupted()
        ValueStorage.clear()
    }

    // --- The shape of the annotations ---

    @Test
    fun metadataAnnotationsTargetClassesAndAreKeptAtRuntime() {
        listOf(
            TestCase::class.java,
            DisabledTest::class.java,
            TestSuite::class.java,
            TestTags::class.java
        ).forEach { annotation ->
            val target = assertNotNull(
                annotation.getAnnotation(java.lang.annotation.Target::class.java),
                "${annotation.simpleName} must declare its target"
            )
            assertTrue(
                target.value.contains(java.lang.annotation.ElementType.TYPE),
                "${annotation.simpleName} must target classes"
            )
            val retention = assertNotNull(
                annotation.getAnnotation(java.lang.annotation.Retention::class.java),
                "${annotation.simpleName} must declare its retention"
            )
            assertEquals(
                java.lang.annotation.RetentionPolicy.RUNTIME,
                retention.value,
                "${annotation.simpleName} must be kept at runtime"
            )
        }
    }

    @Test
    fun requiredValuesOfTheAnnotationsHaveNoDefault() {
        val testCaseId = TestCase::class.java.getDeclaredMethod("id")
        val testCaseName = TestCase::class.java.getDeclaredMethod("name")
        val reason = DisabledTest::class.java.getDeclaredMethod("reason")
        assertNull(testCaseId.defaultValue, "TestCase.id must be required")
        assertNull(testCaseName.defaultValue, "TestCase.name must be required")
        assertNull(reason.defaultValue, "DisabledTest.reason must be required")
        assertTrue(isVararg(TestSuite::class, "levels"), "TestSuite.levels must be vararg")
        assertTrue(isVararg(TestTags::class, "values"), "TestTags.values must be vararg")
    }

    /** Returns true when the named parameter of the constructor of the annotation is a `vararg`. */
    private fun isVararg(annotation: KClass<out Annotation>, name: String): Boolean {
        val constructor = annotation.constructors.first()
        return constructor.parameters.first { it.name == name }.isVararg
    }

    // --- Reading the metadata ---

    @Test
    fun metadataIsReadFromTheAnnotationsOfTheClass() {
        val metadata = assertNotNull(TestAnnotations.metadata(AnnotatedTest::class))
        assertEquals("TEST_ANNOTATED", metadata.id)
        assertEquals("Annotated test", metadata.name)
        assertEquals(listOf("Section", "Subsection"), metadata.suite)
        assertEquals(listOf("smoke", "regression"), metadata.tags)
        assertEquals(AnnotatedTest::class, metadata.testClass)
    }

    @Test
    fun tagsAreTrimmedAndDeduplicatedInTheMetadata() {
        val metadata = assertNotNull(TestAnnotations.metadata(UntrimmedTagsTest::class))
        assertEquals(listOf("smoke", "regression"), metadata.tags)
        assertEquals(
            listOf(" smoke ", "smoke", "regression"),
            TestAnnotations.rawTags(UntrimmedTagsTest::class.java),
            "The raw values keep the spaces and the duplicates"
        )
    }

    @Test
    fun missingOptionalAnnotationsGiveEmptyValues() {
        val metadata = assertNotNull(TestAnnotations.metadata(MinimalTest::class))
        assertEquals("TEST_MINIMAL", metadata.id)
        assertTrue(metadata.suite.isEmpty(), "A test without TestSuite has no levels")
        assertTrue(metadata.tags.isEmpty(), "A test without TestTags has no tags")
        assertNull(TestAnnotations.disabled(MinimalTest::class.java))
    }

    // --- The lifecycle of the test ---

    @Test
    fun runSendsTheMetadataAndCallsExecute() {
        val reporter = withReporter {
            AnnotatedTest().run()
            RecordingReporter.forTest("TEST_ANNOTATED")
        }

        assertEquals(listOf("TEST_ANNOTATED.01"), reporter.paths())
        assertEquals(ActionStatus.PASSED, reporter.step("TEST_ANNOTATED.01")?.status)
    }

    @Test
    fun testBuilderCannotBeUsedWithoutExecute() {
        assertTrue(
            java.lang.reflect.Modifier.isAbstract(TestBuilder::class.java.modifiers),
            "TestBuilder must be abstract, so a subclass without execute does not compile"
        )
        val execute = TestBuilder::class.java.getDeclaredMethod("execute")
        assertTrue(
            java.lang.reflect.Modifier.isAbstract(execute.modifiers),
            "execute must be abstract, so a subclass without it does not compile"
        )
    }

    @Test
    fun runWithoutTestCaseThrowsIllegalStateException() {
        val error = assertFailsWith<IllegalStateException> {
            withReporter {
                UnannotatedTest().run()
            }
        }
        assertTrue(
            error.message!!.contains("@TestCase"),
            "The message must name the annotation: ${error.message}"
        )
    }

    @Test
    fun runSendsTheMetadataToTheReceivers() {
        val reporter = withReporter {
            AnnotatedTest().run()
            RecordingReporter.forTest("TEST_ANNOTATED")
        }

        val metadata = assertNotNull(reporter.metadata, "The receiver must get the metadata")
        assertEquals("TEST_ANNOTATED", metadata.id)
        assertEquals("Annotated test", metadata.name)
        assertEquals(listOf("Section", "Subsection"), metadata.suite)
        assertEquals(listOf("smoke", "regression"), metadata.tags)
        assertEquals(AnnotatedTest::class, metadata.testClass)
    }

    // --- The retry of one instance ---

    @Test
    fun runTwiceOnOneInstanceGivesTheSameEvents() {
        val test = RetryTest()
        val first = withReporter {
            test.run()
            RecordingReporter.forTest("TEST_RETRY")
        }
        val firstPaths = first.paths()
        val firstStatuses = first.steps.map { it.status }
        val second = withReporter {
            test.run()
            RecordingReporter.forTest("TEST_RETRY")
        }

        assertEquals(listOf("TEST_RETRY.01", "TEST_RETRY.02"), firstPaths)
        assertEquals(firstPaths, second.paths())
        assertEquals(firstStatuses, second.steps.map { it.status })
        assertEquals(ActionStatus.PASSED, second.step("TEST_RETRY.02")?.status)
    }

    @Test
    fun runTwiceAfterAFailedRequiredStepGivesTheSameEvents() {
        val test = RetryAfterFailureTest()
        val first = withReporter {
            test.run()
            RecordingReporter.forTest("TEST_RETRY_FAILED")
        }
        val firstPaths = first.paths()
        val firstStatuses = first.steps.map { it.status }
        val second = withReporter {
            test.run()
            RecordingReporter.forTest("TEST_RETRY_FAILED")
        }

        assertEquals(listOf("TEST_RETRY_FAILED.01"), firstPaths)
        assertEquals(firstPaths, second.paths())
        assertEquals(firstStatuses, second.steps.map { it.status })
        assertEquals(ActionStatus.FAILED, second.step("TEST_RETRY_FAILED.01")?.status)
    }

    @Test
    fun retryInItsOwnSessionGetsItsOwnReceiver() {
        val test = RetryTest()
        withReporter {
            test.run()
            val first = RecordingReporter.forTest("TEST_RETRY")
            ReporterSession.closeSession()
            ReporterSession.createSession()
            test.run()
            val second = RecordingReporter.forTest("TEST_RETRY")
            assertTrue(first !== second, "The retry must run in its own session of the receivers")
            assertEquals(listOf("TEST_RETRY.01", "TEST_RETRY.02"), second.paths())
        }
    }
}

/** A test with the whole metadata in its annotations. */
@TestCase(id = "TEST_ANNOTATED", name = "Annotated test")
@TestSuite("Section", "Subsection")
@TestTags("smoke", "regression")
private class AnnotatedTest : TestBuilder() {
    override fun execute() {
        step("01", passed("Step of the annotated test"))
    }
}

/** A test without the optional annotations. */
@TestCase(id = "TEST_MINIMAL", name = "Minimal test")
private class MinimalTest : TestBuilder() {
    override fun execute() = Unit
}

/** A test whose tags have the spaces around them and a duplicate. */
@TestCase(id = "TEST_UNTRIMMED", name = "Untrimmed tags")
@TestTags(" smoke ", "smoke", "regression")
private class UntrimmedTagsTest : TestBuilder() {
    override fun execute() = Unit
}

/** A test without the identity annotation: it has nothing to report. */
private class UnannotatedTest : TestBuilder() {
    override fun execute() = Unit
}

/** A test that runs twice on one instance. */
@TestCase(id = "TEST_RETRY", name = "Retry of the test")
private class RetryTest : TestBuilder() {
    override fun execute() {
        step("01", passed("First step"))
        step("02", passed("Second step"))
    }
}

/** A test whose required step fails: the retry must start from the clean state. */
@TestCase(id = "TEST_RETRY_FAILED", name = "Retry after a failed step")
private class RetryAfterFailureTest : TestBuilder() {
    override fun execute() {
        step("01", actionData(ActionStatus.FAILED, "Failing step"))
        step("02", passed("Skipped step"))
    }
}
