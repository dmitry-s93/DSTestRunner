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

import action.ActionData
import reporter.allure.AllureReporter

/**
 * The scope of the body of a step: the receiver of the lambda of a composite step.
 *
 * The scope is an interface that [TestBuilder] implements, so the receiver of the lambda is the
 * test itself: `this` inside the lambda is the instance of the test, it can be cast to
 * [TestBuilder] and it can be passed to the helpers as `parent: Any`. The narrower scopes
 * [StepsScope] and [HookScope] declare the blocks that are not allowed there as deprecated with
 * [DeprecationLevel.ERROR], so a forbidden combination of the blocks does not compile.
 */
interface StepScope {
    /**
     * Executes a composite step: the steps called in [function] are the nested steps of the step.
     *
     * The failure of a required nested step stops the rest of the nested steps of the level, but
     * the code of the body that follows the steps still runs, so the block `after` of the step is
     * executed.
     *
     * The step is required by default: a failed or broken step stops the level that owns it.
     * [optional] makes the step optional: the step is written to the report and the level that
     * owns it goes on.
     */
    fun step(id: String, name: String, optional: Boolean = false, function: StepScope.() -> Unit)

    /**
     * Executes an atomic step: the action is executed at once and its result is the result of the
     * step.
     *
     * The name of the step is [name] when it is not empty, otherwise the name of the action that
     * [actionData] carries. The step is required by default: a failed or broken step stops the
     * level that owns it. [optional] makes the step optional: the step is written to the report
     * and the level that owns it goes on.
     */
    fun step(id: String, actionData: ActionData, name: String = "", optional: Boolean = false)

    /**
     * Runs a block of the steps of the current level.
     *
     * The block is deprecated: the steps of a composite step are called in its body without a
     * wrapper.
     */
    @Deprecated(
        "The steps of a composite step are called in its body: the steps block is not needed",
        ReplaceWith("run function()")
    )
    fun steps(function: StepsScope.() -> Unit)

    /** Runs the preparation block of the current level. */
    fun before(function: HookScope.() -> Unit)

    /** Runs the completion block of the current level. */
    fun after(function: HookScope.() -> Unit)

    /**
     * Makes the current composite step optional.
     *
     * The call is deprecated: the optionality is passed to `step(...)` with `optional = true`. The
     * call applies to the composite step only when it is made directly in the body of the step
     * before the nested steps; any other call is ignored and writes a warning to the log.
     */
    @Deprecated(
        "Pass optional = true to step(...) instead of calling optional()",
        ReplaceWith("")
    )
    fun optional()

    /**
     * Sets the metadata of the report of the test.
     *
     * The metadata belongs to the test, so the call is allowed at the level of the test only: the
     * declaration is deprecated with [DeprecationLevel.ERROR], so the call does not compile inside
     * a step or a hook.
     */
    @Deprecated(
        "The metadata of the report is set at the level of the test, not inside a step or a hook",
        level = DeprecationLevel.ERROR
    )
    fun allure(function: AllureReporter.() -> Unit)
}
