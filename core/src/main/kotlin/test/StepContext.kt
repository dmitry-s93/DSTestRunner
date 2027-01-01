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

import action.ActionStatus

/**
 * The hook whose block is running at a level of nesting.
 *
 * The passing steps of a hook are not added to the reports, a failed step is always added.
 */
internal enum class StepHook {
    BEFORE,
    AFTER
}

/**
 * The state of one level of nesting of the steps of a test.
 *
 * The test itself and every composite step have their own context, so the steps of one level never
 * touch the state of another level: the optionality of the next step, the accumulated status, the
 * failure of a block and the hook of the running block belong to the context of that level only.
 *
 * The context is an internal detail of the package: the test code reaches the state through
 * [TestBuilder] only.
 */
internal class StepContext(
    /** The path of the container: the identifier of the test, then the identifiers of the parent steps. */
    val path: String,
    /** The hook whose block is running at this level, or null when the level runs outside a hook. */
    var hook: StepHook? = null
) {
    /**
     * Whether the next step of this level is required; the parameter `optional` of `step(...)` clears
     * the flag.
     */
    var required: Boolean = true

    /** The worst status of the steps executed at this level. */
    var status: ActionStatus = ActionStatus.PASSED

    /** A required step of this level failed, so the blocks of this level that follow are skipped. */
    var failedBlock: Boolean = false

    /** The number of blocks of this level that are running now; zero means the code runs outside a block. */
    var blockDepth: Int = 0

    /** The container itself failed: an error of its body or of its hooks. */
    var ownFailure: Boolean = false
}
