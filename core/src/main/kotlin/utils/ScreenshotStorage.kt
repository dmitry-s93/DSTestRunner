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

import java.awt.image.BufferedImage
import java.io.File
import java.nio.file.Paths
import javax.imageio.ImageIO

/**
 * Reads and writes the screenshots of a step: the baseline, the actual and the diff images.
 *
 * The paths of the files are built here from the settings of the comparison and the identifiers of
 * the step, so the comparison itself works with images only.
 */
class ScreenshotStorage(
    private val settings: ImageComparisonSettings,
    testId: String,
    parentId: String,
    stepId: String
) {
    private val fileName = "${parentId.replace(".", "_")}_$stepId"

    /** Path of the baseline image relative to the baseline screenshot directory. */
    val baselineImagePath: String = Paths.get(testId, "$fileName.png").toString()

    /** Path of the actual image relative to the actual screenshot directory. */
    val actualImagePath: String =
        Paths.get(settings.sessionId.toString(), testId, "$fileName.png").toString()

    /** Path of the diff image relative to the actual screenshot directory. */
    val diffImagePath: String =
        Paths.get(settings.sessionId.toString(), testId, "${fileName}_marked.png").toString()

    private val baselineImageFile = Paths.get(settings.baselineScreenshotDir, baselineImagePath).toFile()
    private val actualImageFile = Paths.get(settings.actualScreenshotDir, actualImagePath).toFile()
    private val diffImageFile = Paths.get(settings.actualScreenshotDir, diffImagePath).toFile()

    /**
     * Reads the baseline image, or returns null when the baseline file does not exist.
     */
    fun readBaselineImage(): BufferedImage? {
        if (!baselineImageFile.exists())
            return null
        return ImageIO.read(baselineImageFile)
    }

    /**
     * Writes the actual screenshot of the step.
     */
    fun saveActualImage(image: BufferedImage) {
        saveImage(actualImageFile, image)
    }

    /**
     * Writes the baseline screenshot of the step.
     */
    fun saveBaselineImage(image: BufferedImage) {
        saveImage(baselineImageFile, image)
    }

    /**
     * Writes the diff screenshot of the step.
     */
    fun saveDiffImage(image: BufferedImage) {
        saveImage(diffImageFile, image)
    }

    private fun saveImage(file: File, image: BufferedImage) {
        ImageUtils().saveImage(image, file)
    }
}
