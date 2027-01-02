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
 * Marks the test that is switched off.
 *
 * The runner reads the annotation before the test is created: the class is neither instantiated nor
 * given to the worker, so a disabled test costs nothing and leaves no event in the reports. The
 * status of a disabled test is not reported as skipped: the test is simply not started.
 *
 * The reason is required and must not be blank: it is printed in the list of the disabled tests of
 * the run, so the one who reads the console sees why the test does not run.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class DisabledTest(
    /** The reason why the test is switched off. Must not be blank. */
    val reason: String
)
