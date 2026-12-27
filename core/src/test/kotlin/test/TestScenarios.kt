/* Copyright 2026 DSTestRunner Contributors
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

import storage.ValueStorage

/**
 * Scenarios that the worker of the run constructs through reflection, so every scenario is a
 * top-level class with a no-argument constructor.
 */

/** A scenario with a top-level composite step that throws an error from the code of the test. */
class TopLevelStepErrorScenario : TestBuilder("TEST_TOP", "Top level step with an error") {
    init {
        ValueStorage.setValue("key", "value")
        steps {
            step("01", "Block") {
                throw IllegalStateException("error in the code of the test")
            }
        }
    }
}

/** A scenario with a top-level step outside a block that throws an error from the code of the test. */
class TopLevelStepOutsideBlockScenario : TestBuilder("TEST_TOP_OUTSIDE", "Top level step outside a block") {
    init {
        step("01", "Block") {
            throw IllegalStateException("error in the code of the test")
        }
        step("02", "Step after the error") { }
    }
}

/** A scenario whose code throws an error in `init` before any step. */
class InitErrorBeforeStepsScenario : TestBuilder("TEST_INIT", "Error in init before the steps") {
    init {
        throw IllegalStateException("error in init before any step")
    }
}

/** A scenario whose code throws an error in `init` between the blocks. */
class InitErrorBetweenBlocksScenario : TestBuilder("TEST_BETWEEN", "Error in init between the blocks") {
    init {
        steps {
            step("01", "Block") { }
        }
        throw IllegalStateException("error in init between the blocks")
    }
}
