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

/**
 * Runs the action and builds the data of its step.
 *
 * The function measures the time of the step, applies the block of the configuration of the
 * action, executes the action, collects its parameters, resolves the name of the step and takes
 * the screenshot when the action implements [HasScreenshot].
 *
 * The name of the step is [ActionReturn.customName] when the block of the action sets it, otherwise
 * the name of the action itself.
 */
fun <T : BaseAction> runAction(action: T, function: (T.() -> Unit)? = null): ActionData {
    val startTime = System.currentTimeMillis()
    function?.invoke(action)
    val result = action.execute()
    val parameters = action.getParameters()
    val name = action.run { customName.ifEmpty { getName() } }
    val screenshot = (action as? HasScreenshot)?.getScreenshot()
    val stopTime = System.currentTimeMillis()
    return ActionData(result, parameters, name, startTime, stopTime, screenshot)
}
