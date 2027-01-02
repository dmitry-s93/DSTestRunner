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

import reporter.TestMetadata
import kotlin.reflect.KClass

/**
 * Reads the annotations of the metadata of a test class.
 *
 * The annotations are read by the plain reflection of Java, so the core does not need the Kotlin
 * reflection at run time. The class of the test is the only thing the reader needs: the annotations
 * of the metadata belong to the core, so the reader is the single place that knows their shape.
 */
internal object TestAnnotations {
    /** The identity of the test, or null when the class has no [TestCase] annotation. */
    fun testCase(testClass: Class<*>): TestCase? = testClass.getAnnotation(TestCase::class.java)

    /** The levels of the suite of the test, from the top section to the bottom one. */
    fun suiteLevels(testClass: Class<*>): List<String> =
        testClass.getAnnotation(TestSuite::class.java)?.levels?.toList() ?: emptyList()

    /**
     * The tags of the test as they are written, without trimming and without dropping duplicates:
     * the runner validates the values in this form.
     */
    fun rawTags(testClass: Class<*>): List<String> =
        testClass.getAnnotation(TestTags::class.java)?.values?.toList() ?: emptyList()

    /**
     * The tags of the test as the metadata of the test carries them: trimmed at both ends, without
     * duplicates, in the order they are written.
     */
    fun tags(testClass: Class<*>): List<String> =
        rawTags(testClass).map { it.trim() }.distinct()

    /** The reason why the test is switched off, or null when the test is not disabled. */
    fun disabled(testClass: Class<*>): DisabledTest? =
        testClass.getAnnotation(DisabledTest::class.java)

    /**
     * Builds the metadata of the test from its annotations.
     *
     * Returns null when the class has neither [TestCase] nor the metadata of the internal seam of
     * the test stand of the framework: such a test cannot say what it is.
     */
    fun metadata(testClass: KClass<*>): TestMetadata? {
        val testCase = testCase(testClass.java) ?: return null
        return TestMetadata(
            id = testCase.id,
            name = testCase.name,
            suite = suiteLevels(testClass.java),
            tags = tags(testClass.java),
            testClass = testClass
        )
    }
}
