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

package config

import utils.ImageComparisonSettings

/**
 * Builds the settings of a screenshot comparison from the configuration of the run.
 *
 * The settings are assembled on every call from the values the configuration holds at that moment:
 * the provider keeps no state and caches nothing, so a change of the configuration between the
 * steps is seen by the next step.
 */
internal class ComparisonSettingsProvider {
    /** Returns the settings of the comparison for the values of the configuration of the moment. */
    fun settings(): ImageComparisonSettings {
        return ImageComparisonSettings(
            actualScreenshotDir = ScreenshotConfig.actualScreenshotDir,
            baselineScreenshotDir = ScreenshotConfig.baselineScreenshotDir,
            saveBaselineIfMissing = ScreenshotConfig.saveBaselineIfMissing,
            expandIgnoredAreasByPixels = ScreenshotConfig.expandIgnoredAreasByPixels,
            allowableDifference = ScreenshotConfig.allowableDifference,
            sessionId = MainConfig.sessionId
        )
    }
}
