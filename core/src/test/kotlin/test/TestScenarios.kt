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
 * top-level class with a no-argument constructor and the annotations of its metadata.
 */

/** A scenario with a top-level composite step that throws an error from the code of the test. */
@TestCase(id = "TEST_TOP", name = "Top level step with an error")
class TopLevelStepErrorScenario : TestBuilder() {
    override fun execute() {
        ValueStorage.setValue("key", "value")
        step("01", "Block") {
            throw IllegalStateException("error in the code of the test")
        }
    }
}

/** A scenario with a top-level step outside a block that throws an error from the code of the test. */
@TestCase(id = "TEST_TOP_OUTSIDE", name = "Top level step outside a block")
class TopLevelStepOutsideBlockScenario : TestBuilder() {
    override fun execute() {
        step("01", "Block") {
            throw IllegalStateException("error in the code of the test")
        }
        step("02", "Step after the error") { }
    }
}

/** A scenario whose code throws an error in `execute` before any step. */
@TestCase(id = "TEST_INIT", name = "Error in execute before the steps")
class ErrorBeforeStepsScenario : TestBuilder() {
    override fun execute() {
        throw IllegalStateException("error before any step")
    }
}

/** A scenario whose code throws an error in `execute` between the blocks. */
@TestCase(id = "TEST_BETWEEN", name = "Error in execute between the blocks")
class ErrorBetweenBlocksScenario : TestBuilder() {
    override fun execute() {
        step("01", "Block") { }
        throw IllegalStateException("error between the blocks")
    }
}
