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

package action

import config.Localization

/**
 * The base class of the actions of the framework.
 *
 * [execute] runs [perform] and turns an exception thrown by it into the result of the step: the step
 * becomes broken, the message is read from the localization by [getErrorKey] and the trace of the
 * exception is kept. An action writes no `try`/`catch` block of its own: [perform] returns an
 * explicit `broke(...)` or `fail(...)` only for a check of the conditions of the step that throws
 * nothing, for example an empty URL of a page.
 */
abstract class BaseAction : ActionReturn(), Action {

    /**
     * Runs the action and returns the result of the step.
     *
     * The exceptions of the action do not leave the method: the exception is turned into a broken
     * result with the message of the action and the trace of the exception.
     */
    final override fun execute(): ActionResult {
        return try {
            perform()
        } catch (e: Exception) {
            broke(Localization.get(getErrorKey(), e.message), e.stackTraceToString())
        }
    }

    /**
     * Runs the action itself and returns the result of the step.
     */
    abstract fun perform(): ActionResult

    /**
     * Returns the key of the localization message about an error of the action.
     *
     * The key is built from the name of the class of the action, so an action whose message is
     * stored under another key overrides the method.
     */
    open fun getErrorKey(): String {
        return "${javaClass.simpleName}.GeneralError"
    }
}
