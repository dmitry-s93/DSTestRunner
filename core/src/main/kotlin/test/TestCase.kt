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
 * The identifier and the name of a test case.
 *
 * The annotation is required on every class of the [TestList]: the identifier and the name are the
 * identity of the test in the reports, so a class without the annotation is rejected by the runner
 * before any test starts. Both values must not be blank and the identifier must be unique within
 * the whole list of the test source.
 *
 * The identifier becomes the path of the test in the report: the steps of the test get the paths
 * `id.01`, `id.01.02` and so on. The name is the name of the test that the reports show.
 *
 * The annotation is read by the runner before the test is created and by [TestBuilder.run] when the
 * test starts, so a class whose metadata is given through the internal seam of the test stand of
 * the framework is the only case without the annotation.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class TestCase(
    /** The unique identifier of the test case. Must not be blank. */
    val id: String,
    /** The name of the test case that the reports show. Must not be blank. */
    val name: String
)
