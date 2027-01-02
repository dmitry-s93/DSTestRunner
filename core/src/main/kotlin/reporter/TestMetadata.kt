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

package reporter

import kotlin.reflect.KClass

/**
 * The metadata of a test that the receivers of the reports get when the test starts.
 *
 * The metadata is what the test says about itself before its steps run: the identity of the test,
 * the path of its suite and its tags. The class of the test comes with the metadata, so a receiver
 * that maps the test to its own system of the reports reads the annotations of that system itself:
 * the core does not know the fields of a concrete reporter.
 *
 * The lists are copied and made read-only, so a receiver cannot change the metadata of the test nor
 * the metadata that another receiver gets.
 */
class TestMetadata(
    /** The identifier of the test case. */
    val id: String,
    /** The name of the test case. */
    val name: String,
    /** The levels of the suite of the test, from the top section to the bottom one. */
    suite: List<String>,
    /** The tags of the test: trimmed at both ends, without duplicates. */
    tags: List<String>,
    /** The class of the test, so a receiver reads its own annotations itself. */
    val testClass: KClass<*>
) {
    /** The levels of the suite of the test, from the top section to the bottom one. */
    val suite: List<String> = suite.toList()

    /** The tags of the test: trimmed at both ends, without duplicates. */
    val tags: List<String> = tags.toList()
}
