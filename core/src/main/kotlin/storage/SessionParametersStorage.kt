/* Copyright 2024 DSTestRunner Contributors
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

package storage

class SessionParametersStorage {
    companion object {
        /** The number of the threads of the run: the size of the pool of the workers. */
        var threadCount: Int = 0

        /**
         * The number of the tests that start in the run: the tests left after the argument `-tests`,
         * the filters by the metadata and the disabled tests are taken apart. The reports use it as
         * the number of the tests of the run, so a test that does not start is not counted.
         */
        var testCount: Int = 0
    }
}