/* Copyright 2023 DSTestRunner Contributors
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

package logger

import action.ActionResult
import action.ActionStatus

/**
 * Prints the lines of the test steps to the console.
 *
 * A line carries the current time, the identifier of the thread, the colored status, the colored
 * identifier and name of the step. The message of the result, when present, is printed on the next
 * line in the color of the status. The lines of the steps are printed always: the level of the
 * framework lines does not filter them.
 */
object TestLogger {
    fun log(id: String, parentId: String, testName: String, actionResult: ActionResult) {
        val result = actionResult.getStatus()

        val ansiColor = when (result) {
            ActionStatus.PASSED -> Color.ANSI_BRIGHT_GREEN
            ActionStatus.FAILED -> Color.ANSI_BRIGHT_RED
            ActionStatus.BROKEN -> Color.ANSI_BRIGHT_YELLOW
        }

        val message = actionResult.getMessage()?.let { "\n$ansiColor$it${Color.ANSI_RESET}" }.orEmpty()
        val dateTime = LogUtils.currentTime()
        val threadId = LogUtils.currentThreadId()
        val stepResult = "$ansiColor$result${Color.ANSI_RESET}"
        val stepId = "${Color.ANSI_BRIGHT_CYAN}$parentId.$id${Color.ANSI_RESET}"
        val stepName = "${Color.ANSI_BRIGHT_CYAN}$testName${Color.ANSI_RESET}"

        println("$dateTime $threadId $stepResult --> $stepId : $stepName$message")
    }
}
