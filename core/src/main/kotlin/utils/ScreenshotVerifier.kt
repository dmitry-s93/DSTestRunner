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

package utils

import action.ActionResult
import action.ImageComparisonData
import action.ScreenshotData

/**
 * The data of a step that the verification of its screenshot works with: the identifiers the paths
 * of the screenshots are built from and the screenshot itself.
 *
 * [parentId] is the path of the container of the step and [stepId] is the identifier of the step
 * inside that container.
 */
internal class StepScreenshotData(
    val testId: String,
    val parentId: String,
    val stepId: String,
    val screenshot: ScreenshotData
)

/**
 * Verifies the screenshot of a step: compares it with the baseline image of the same test and step
 * and returns the result of the step together with the images and the paths of the comparison.
 *
 * Everything the verification depends on comes from the caller: the data of the step, the settings
 * of the comparison and the function that localizes the message. The verifier keeps no state and
 * reads no global values, so it can be created and called in isolation. An [Error] of the
 * comparison is not caught and is thrown to the caller; an [Exception] becomes a broken step with
 * the message of the error.
 */
internal class ScreenshotVerifier(
    private val step: StepScreenshotData,
    private val settings: ImageComparisonSettings,
    private val localize: (String, Array<out Any?>) -> String
) {
    /**
     * Compares the screenshot of the step with the baseline and returns the result of the step
     * together with the comparison data to show in the report.
     */
    fun verify(): Pair<ActionResult, ImageComparisonData> {
        val storage = ScreenshotStorage(settings, step.testId, step.parentId, step.stepId)
        return ImageComparison(storage, settings, localize, step.screenshot).compare()
    }
}
