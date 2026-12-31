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
 * An action that returns a screenshot of the step.
 *
 * The function that launches the action takes the screenshot through this interface and passes it
 * to [ActionData], so an action that does not implement the interface leaves the screenshot empty.
 */
interface HasScreenshot {
    /**
     * Returns the screenshot of the step, or null when the action has no screenshot.
     */
    fun getScreenshot(): ScreenshotData?
}
