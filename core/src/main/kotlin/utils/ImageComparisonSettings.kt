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

/**
 * Immutable settings of a screenshot comparison.
 *
 * The values come from the caller, so the comparison does not read the global configuration and can
 * be created in isolation. Every property is read only for the whole life of the instance.
 */
class ImageComparisonSettings(
    /** Directory where the actual and the diff screenshots are stored. */
    val actualScreenshotDir: String,
    /** Directory where the baseline screenshots are stored. */
    val baselineScreenshotDir: String,
    /** Saves the actual screenshot as the baseline when the baseline is missing. */
    val saveBaselineIfMissing: Boolean,
    /** Number of pixels the ignored areas are expanded by before the comparison. */
    val expandIgnoredAreasByPixels: Int,
    /** Largest number of differing pixels that still counts as a match. */
    val allowableDifference: Int,
    /** Identifier of the run, used as the directory of the actual screenshots of the run. */
    val sessionId: Long
)
