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
 * The tags of a test case.
 *
 * The tags are labels of the test: the runner selects the tests by them, a tag of the argument
 * `-tags` matches the tag of the test regardless of the case. The tags are passed to the receivers
 * of the reports as a part of the metadata of the test.
 *
 * Every value must not be blank: the check is made on the values as they are written, before the
 * spaces are trimmed and the duplicates are dropped. When the metadata of the test is collected, the
 * values are trimmed at both ends and the duplicates are removed, so `" smoke "` and `"smoke"` give
 * one tag `smoke`.
 *
 * The annotation is optional: a test without it has no tags.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
annotation class TestTags(
    /** The tags of the test case. Every value must not be blank. */
    vararg val values: String
)
