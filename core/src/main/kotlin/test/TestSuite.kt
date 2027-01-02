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

/**
 * The hierarchy of the sections of a test: the path of the suite the test belongs to.
 *
 * The levels are ordered from the top section to the bottom one, the same way a path of folders is
 * ordered. The annotation is metadata of the test only: the runner filters the list of the tests by
 * the levels, and a receiver of the reports may map them to the hierarchy of its own report, for
 * example the top levels to the groups of the report. The mapping belongs to the reporter, so the
 * number of the levels it reads and the meaning of every level are its own business.
 *
 * The nesting is limited to [MAX_LEVELS] levels: a test with a deeper hierarchy is rejected by the
 * runner before any test starts. Every level must not be blank. The levels are compared as they are
 * written, the case matters.
 *
 * The annotation is optional: a test without it has no suite path.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class TestSuite(
    /** The levels of the hierarchy, from the top section to the bottom one. At most [MAX_LEVELS]. */
    vararg val levels: String
) {
    companion object {
        /** The maximum number of the levels of the hierarchy of a test. */
        const val MAX_LEVELS: Int = 10
    }
}
