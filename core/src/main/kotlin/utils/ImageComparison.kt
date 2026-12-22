/* Copyright 2024 DSTestRunner Contributors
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
import action.ActionStatus
import action.ImageComparisonData
import action.ScreenshotData
import logger.Logger
import pazone.ashot.Screenshot
import pazone.ashot.comparison.ImageDiffer
import pazone.ashot.coordinates.Coords
import java.awt.Graphics
import java.awt.image.BufferedImage
import javax.swing.GrayFilter

/**
 * Compares the screenshot of a step with its baseline and reports the result of the step.
 *
 * The settings, the messages and the storage of the screenshots come from the caller, so the class
 * keeps no mutable state and does not read the global configuration: a comparison can be created
 * and run in isolation.
 *
 * The steps of [compare] keep their order: the ignored areas are marked on the actual screenshot,
 * the actual screenshot is saved, the baseline is read and the images are compared. The order is
 * part of the result, because the saved actual screenshot carries the marked ignored areas.
 */
class ImageComparison(
    private val storage: ScreenshotStorage,
    private val settings: ImageComparisonSettings,
    private val localize: (String, Array<out Any?>) -> String,
    screenshotData: ScreenshotData
) {
    private val actualImage = screenshotData.image
    private val ignoredAreas = screenshotData.ignoredAreas
    private val coordsToCompare = screenshotData.coordsToCompare

    /**
     * Compares the actual screenshot with the baseline and returns the status of the step together
     * with the images and paths to show in the report.
     *
     * An [Exception] of the comparison is reported as a broken step with the stack trace. An
     * [Error] is not caught: it is thrown to the caller.
     */
    fun compare(): Pair<ActionResult, ImageComparisonData> {
        if (settings.actualScreenshotDir.isEmpty() || settings.baselineScreenshotDir.isEmpty())
            return outcome(pathsNotSpecifiedOutcome())
        return try {
            outcome(compareScreenshots())
        } catch (e: Exception) {
            outcome(errorOutcome(e))
        }
    }

    private fun compareScreenshots(): Outcome {
        markIgnoredAreas(actualImage, ignoredAreas)
        storage.saveActualImage(actualImage)
        val baselineImage = storage.readBaselineImage()
        if (baselineImage == null)
            return missingBaselineOutcome()
        return comparisonOutcome(baselineImage)
    }

    private fun missingBaselineOutcome(): Outcome {
        if (!settings.saveBaselineIfMissing)
            return baselineMissingOutcome()
        storage.saveBaselineImage(actualImage)
        return baselineSavedOutcome()
    }

    private fun comparisonOutcome(baselineImage: BufferedImage): Outcome {
        val diffImage = findDifference(baselineImage)
        if (diffImage == null)
            return matchOutcome(baselineImage)
        return mismatchOutcome(baselineImage, diffImage)
    }

    private fun pathsNotSpecifiedOutcome(): Outcome {
        return Outcome(
            ActionStatus.BROKEN,
            messageKey = "ScreenshotCompare.ScreenshotPathsNotSpecified",
        )
    }

    private fun baselineMissingOutcome(): Outcome {
        return Outcome(
            ActionStatus.BROKEN,
            messageKey = "ScreenshotCompare.BaselineScreenshotMissing",
            mismatch = true,
            withActualImagePath = true,
        )
    }

    private fun baselineSavedOutcome(): Outcome {
        return Outcome(
            ActionStatus.BROKEN,
            messageKey = "ScreenshotCompare.BaselineScreenshotMissingWithSave",
            mismatch = true,
            withActualImagePath = true,
            baselineImage = actualImage,
        )
    }

    private fun matchOutcome(baselineImage: BufferedImage): Outcome {
        return Outcome(
            ActionStatus.PASSED,
            withActualImagePath = true,
            baselineImage = baselineImage,
        )
    }

    private fun mismatchOutcome(baselineImage: BufferedImage, diffImage: BufferedImage): Outcome {
        return Outcome(
            ActionStatus.BROKEN,
            messageKey = "ScreenshotCompare.ActualScreenshotNotMatchBaseline",
            mismatch = true,
            withActualImagePath = true,
            baselineImage = baselineImage,
            diffImage = diffImage,
        )
    }

    private fun errorOutcome(e: Exception): Outcome {
        return Outcome(
            ActionStatus.BROKEN,
            messageKey = "ScreenshotCompare.GeneralError",
            messageArgs = arrayOf(e.message),
            trace = e.stackTraceToString(),
        )
    }

    /**
     * The only place where the result of the step is assembled: the outcome of a branch becomes the
     * status of the step and the images to show in the report.
     */
    private fun outcome(result: Outcome): Pair<ActionResult, ImageComparisonData> {
        val message = result.messageKey?.let { key -> localize(key, result.messageArgs) }
        val actionResult = ActionResult(result.status, message, result.trace)
        val comparisonData = ImageComparisonData(
            actualImage = actualImage,
            actualImagePath = storage.actualImagePath.takeIf { result.withActualImagePath },
            baselineImage = result.baselineImage,
            baselineImagePath = storage.baselineImagePath.takeIf { result.baselineImage != null },
            diffImage = result.diffImage,
            diffImagePath = storage.diffImagePath.takeIf { result.diffImage != null },
            isComparisonStep = true,
            mismatch = result.mismatch,
        )
        return Pair(actionResult, comparisonData)
    }

    /**
     * Compares the actual screenshot with [baselineImage] and returns the marked diff image when
     * the difference is larger than the allowable one, or null when the images match.
     */
    private fun findDifference(baselineImage: BufferedImage): BufferedImage? {
        val expandedIgnoredAreas = expandAreas(ignoredAreas, settings.expandIgnoredAreasByPixels)
        val baselineScreenshot = createScreenshot(baselineImage, expandedIgnoredAreas)
        val actualScreenshot = createScreenshot(actualImage, expandedIgnoredAreas)
        val imageDiff = ImageDiffer().makeDiff(baselineScreenshot, actualScreenshot)
        if (!imageDiff.hasDiff() || imageDiff.diffSize <= settings.allowableDifference)
            return null
        val diffImage = imageDiff.markedImage
        storage.saveDiffImage(diffImage)
        return diffImage
    }

    private fun createScreenshot(image: BufferedImage, ignoredAreas: Set<Coords>): Screenshot {
        val screenshot = Screenshot(image)
        screenshot.coordsToCompare = coordsToCompare
        screenshot.ignoredAreas = ignoredAreas
        return screenshot
    }

    private fun expandAreas(areas: Set<Coords>, expandByPixels: Int): Set<Coords> {
        if (expandByPixels <= 0)
            return areas.toSet()
        return areas.mapTo(HashSet()) { area -> expandArea(area, expandByPixels) }
    }

    private fun expandArea(area: Coords, expandByPixels: Int): Coords {
        val x = area.x - expandByPixels
        val y = area.y - expandByPixels
        val width = area.width + expandByPixels * 2
        val height = area.height + expandByPixels * 2
        return Coords(x, y, width, height)
    }

    /**
     * Draws the ignored areas of the actual screenshot in grey, so the report shows which parts of
     * the image are out of the comparison. A failed area is logged and skipped: the comparison
     * still runs and the status of the step does not depend on the marking.
     */
    private fun markIgnoredAreas(image: BufferedImage, ignoredAreas: Set<Coords>) {
        if (ignoredAreas.isEmpty())
            return
        val graphics: Graphics = image.createGraphics()
        try {
            ignoredAreas.forEach { area -> markIgnoredArea(image, graphics, area) }
        } finally {
            graphics.dispose()
        }
    }

    private fun markIgnoredArea(image: BufferedImage, graphics: Graphics, area: Coords) {
        try {
            val ignoredImage = image.getSubimage(area.x, area.y, area.width, area.height)
            graphics.drawImage(GrayFilter.createDisabledImage(ignoredImage), area.x, area.y, null)
        } catch (e: Exception) {
            logMarkingFailure(area, e)
        }
    }

    private fun logMarkingFailure(area: Coords, e: Exception) {
        val reason = "${e.javaClass.simpleName}: ${e.message}"
        val areaText = "(${area.x}, ${area.y}, ${area.width}, ${area.height})"
        Logger.warning("Failed to mark the ignored area $areaText: $reason", "ImageComparison")
    }

    /**
     * The result of one branch of the comparison: the status of the step, the message key with its
     * arguments, the trace and the images the branch fills in.
     */
    private class Outcome(
        val status: ActionStatus,
        val messageKey: String? = null,
        val messageArgs: Array<out Any?> = emptyArray(),
        val trace: String? = null,
        val mismatch: Boolean = false,
        val withActualImagePath: Boolean = false,
        val baselineImage: BufferedImage? = null,
        val diffImage: BufferedImage? = null,
    )
}
