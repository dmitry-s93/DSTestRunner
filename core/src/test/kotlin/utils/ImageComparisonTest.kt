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
import action.ActionStatus
import action.ImageComparisonData
import action.ScreenshotData
import config.Localization
import config.MainConfig
import config.ScreenshotConfig
import pazone.ashot.coordinates.Coords
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ImageComparisonTest {
    private val tempDir: Path = Files.createTempDirectory("image-comparison-test")

    private val actualDir: Path = tempDir.resolve("actual")
    private val baselineDir: Path = tempDir.resolve("baseline")

    @AfterTest
    fun deleteTempDir() {
        if (!Files.exists(tempDir))
            return
        Files.walk(tempDir).sorted(Comparator.reverseOrder<Path>()).forEach { Files.delete(it) }
    }

    @Test
    fun compareWithoutScreenshotPathsReturnsBroken() {
        val localizer = RecordingLocalizer()
        val settings = settings(actualScreenshotDir = "", baselineScreenshotDir = baselineDir.toString())
        val actual = createImage(12, 10)

        val (result, data) = comparison(settings, actual, localizer = localizer).compare()

        assertEquals(ActionStatus.BROKEN, result.getStatus())
        assertEquals(listOf("ScreenshotCompare.ScreenshotPathsNotSpecified"), localizer.keys)
        assertEquals(Localization.get("ScreenshotCompare.ScreenshotPathsNotSpecified"), result.getMessage())
        assertNull(result.getTrace())
        assertTrue(data.isComparisonStep)
        assertFalse(data.mismatch)
        assertSame(actual, data.actualImage)
        assertNull(data.actualImagePath)
        assertNull(data.baselineImage)
        assertNull(data.baselineImagePath)
        assertNull(data.diffImage)
        assertNull(data.diffImagePath)
        assertFalse(Files.exists(baselineDir))
    }

    @Test
    fun compareWithMatchingBaselineReturnsPassed() {
        writeBaseline(BASELINE_PATH, createImage(12, 10))
        val actual = readImage(baselineFile(BASELINE_PATH))
        val localizer = RecordingLocalizer()

        val (result, data) = comparison(settings(), actual, localizer = localizer).compare()

        assertEquals(ActionStatus.PASSED, result.getStatus())
        assertNull(result.getMessage())
        assertTrue(localizer.keys.isEmpty())
        assertNull(result.getTrace())
        assertTrue(data.isComparisonStep)
        assertFalse(data.mismatch)
        assertSame(actual, data.actualImage)
        assertEquals(ACTUAL_PATH, data.actualImagePath)
        assertNotNull(data.baselineImage)
        assertEquals(BASELINE_PATH, data.baselineImagePath)
        assertNull(data.diffImage)
        assertNull(data.diffImagePath)
        assertTrue(Files.exists(actualFile(ACTUAL_PATH)))
        assertTrue(Files.exists(baselineFile(BASELINE_PATH)))
    }

    @Test
    fun compareWithDifferentBaselineReturnsBrokenWithDiff() {
        writeBaseline(BASELINE_PATH, createImage(12, 10))
        val actual = createImage(12, 10)
        fillArea(actual, 2, 2, 4, 4, Color.RED)
        val localizer = RecordingLocalizer()

        val (result, data) = comparison(settings(), actual, localizer = localizer).compare()

        assertEquals(ActionStatus.BROKEN, result.getStatus())
        assertEquals(listOf("ScreenshotCompare.ActualScreenshotNotMatchBaseline"), localizer.keys)
        assertEquals(Localization.get("ScreenshotCompare.ActualScreenshotNotMatchBaseline"), result.getMessage())
        assertNull(result.getTrace())
        assertTrue(data.isComparisonStep)
        assertTrue(data.mismatch)
        assertSame(actual, data.actualImage)
        assertEquals(ACTUAL_PATH, data.actualImagePath)
        assertNotNull(data.baselineImage)
        assertEquals(BASELINE_PATH, data.baselineImagePath)
        assertNotNull(data.diffImage)
        assertEquals(DIFF_PATH, data.diffImagePath)
        assertTrue(Files.exists(actualFile(ACTUAL_PATH)))
        assertTrue(Files.exists(actualFile(DIFF_PATH)))
    }

    @Test
    fun compareWithoutBaselineAndWithSaveReturnsBrokenAndSavesBaseline() {
        val actual = createImage(12, 10)
        fillArea(actual, 2, 2, 4, 4, Color.RED)
        val localizer = RecordingLocalizer()
        val settings = settings(saveBaselineIfMissing = true)

        val (result, data) = comparison(settings, actual, localizer = localizer).compare()

        assertEquals(ActionStatus.BROKEN, result.getStatus())
        assertEquals(listOf("ScreenshotCompare.BaselineScreenshotMissingWithSave"), localizer.keys)
        assertEquals(Localization.get("ScreenshotCompare.BaselineScreenshotMissingWithSave"), result.getMessage())
        assertNull(result.getTrace())
        assertTrue(data.isComparisonStep)
        assertTrue(data.mismatch)
        assertSame(actual, data.actualImage)
        assertEquals(ACTUAL_PATH, data.actualImagePath)
        assertSame(actual, data.baselineImage)
        assertEquals(BASELINE_PATH, data.baselineImagePath)
        assertNull(data.diffImage)
        assertNull(data.diffImagePath)
        assertTrue(Files.exists(baselineFile(BASELINE_PATH)))
        assertEquals(actual.getRGB(2, 2), readImage(baselineFile(BASELINE_PATH)).getRGB(2, 2))
    }

    @Test
    fun compareWithoutBaselineAndWithoutSaveReturnsBroken() {
        val actual = createImage(12, 10)
        val localizer = RecordingLocalizer()

        val (result, data) = comparison(settings(saveBaselineIfMissing = false), actual, localizer = localizer)
            .compare()

        assertEquals(ActionStatus.BROKEN, result.getStatus())
        assertEquals(listOf("ScreenshotCompare.BaselineScreenshotMissing"), localizer.keys)
        assertEquals(Localization.get("ScreenshotCompare.BaselineScreenshotMissing"), result.getMessage())
        assertNull(result.getTrace())
        assertTrue(data.isComparisonStep)
        assertTrue(data.mismatch)
        assertSame(actual, data.actualImage)
        assertEquals(ACTUAL_PATH, data.actualImagePath)
        assertNull(data.baselineImage)
        assertNull(data.baselineImagePath)
        assertNull(data.diffImage)
        assertNull(data.diffImagePath)
        assertFalse(Files.exists(baselineFile(BASELINE_PATH)))
    }

    @Test
    fun compareWithFailedScreenshotSaveReturnsBrokenWithTrace() {
        val blockedDir = tempDir.resolve("blocked")
        Files.writeString(blockedDir, "a file in place of a directory")
        val actual = createImage(12, 10)
        val localizer = RecordingLocalizer()
        val settings = settings(actualScreenshotDir = blockedDir.toString())

        val (result, data) = comparison(settings, actual, localizer = localizer).compare()

        assertEquals(ActionStatus.BROKEN, result.getStatus())
        assertEquals(listOf("ScreenshotCompare.GeneralError"), localizer.keys)
        val errorText = localizer.calls.single().args.single() as String
        assertTrue(errorText.isNotBlank())
        val message = result.getMessage()
        assertNotNull(message)
        assertTrue(message.contains(errorText))
        val trace = result.getTrace()
        assertNotNull(trace)
        assertTrue(trace.contains("Exception"))
        assertTrue(trace.contains("at utils.ScreenshotStorage"))
        assertTrue(data.isComparisonStep)
        assertFalse(data.mismatch)
        assertSame(actual, data.actualImage)
        assertNull(data.actualImagePath)
        assertNull(data.baselineImage)
        assertNull(data.baselineImagePath)
        assertNull(data.diffImage)
        assertNull(data.diffImagePath)
    }

    @Test
    fun comparisonUsesPassedSettingsInsteadOfGlobalConfiguration() {
        assertEquals("", ScreenshotConfig.actualScreenshotDir)
        assertEquals("", ScreenshotConfig.baselineScreenshotDir)
        assertNotEquals(MainConfig.sessionId, SESSION_ID)
        writeBaseline(BASELINE_PATH, createImage(12, 10))
        val actual = readImage(baselineFile(BASELINE_PATH))
        val localizer = RecordingLocalizer()

        val (result, data) = comparison(settings(), actual, localizer = localizer).compare()

        assertEquals(ActionStatus.PASSED, result.getStatus())
        assertTrue(localizer.keys.isEmpty())
        assertEquals(ACTUAL_PATH, data.actualImagePath)
        assertEquals(BASELINE_PATH, data.baselineImagePath)
        assertTrue(Files.exists(actualFile(ACTUAL_PATH)))
        assertTrue(Files.exists(baselineFile(BASELINE_PATH)))
    }

    @Test
    fun repeatedComparisonOnOneInstanceReturnsSameResult() {
        writeBaseline(BASELINE_PATH, createImage(12, 10))
        val actual = createImage(12, 10)
        fillArea(actual, 2, 2, 4, 4, Color.RED)
        val comparison = comparison(settings(), actual)

        val first = comparison.compare()
        deleteDirectoryContents(actualDir)
        val second = comparison.compare()

        assertEquals(ActionStatus.BROKEN, first.first.getStatus())
        assertEquals(first.first.getStatus(), second.first.getStatus())
        assertEquals(first.first.getMessage(), second.first.getMessage())
        assertEquals(first.second.mismatch, second.second.mismatch)
        assertEquals(first.second.actualImagePath, second.second.actualImagePath)
        assertEquals(first.second.baselineImagePath, second.second.baselineImagePath)
        assertEquals(first.second.diffImagePath, second.second.diffImagePath)
        assertTrue(Files.exists(actualFile(DIFF_PATH)))
    }

    @Test
    fun assertionErrorOfIgnoredAreaIsNotCaught() {
        val image = object : BufferedImage(12, 10, BufferedImage.TYPE_INT_RGB) {
            override fun getSubimage(x: Int, y: Int, w: Int, h: Int): BufferedImage {
                throw AssertionError("boom")
            }
        }
        val comparison = comparison(settings(), image, ignoredAreas = setOf(Coords(2, 2, 4, 4)))

        assertFailsWith<AssertionError> { comparison.compare() }
    }

    @Test
    fun ignoredAreaOutsideImageIsLoggedAndDoesNotChangeStatus() {
        writeBaseline(BASELINE_PATH, createImage(12, 10))
        val actual = readImage(baselineFile(BASELINE_PATH))
        val localizer = RecordingLocalizer()
        val comparison = comparison(
            settings(),
            actual,
            ignoredAreas = setOf(Coords(50, 50, 5, 5)),
            localizer = localizer
        )

        val (outcome, output) = captureOutput { comparison.compare() }

        assertEquals(ActionStatus.PASSED, outcome.first.getStatus())
        assertNull(outcome.first.getMessage())
        assertTrue(localizer.keys.isEmpty())
        assertEquals(ACTUAL_PATH, outcome.second.actualImagePath)
        assertTrue(output.contains("WARN"))
        assertTrue(output.contains("RasterFormatException"))
        assertTrue(Files.exists(actualFile(ACTUAL_PATH)))
    }

    @Test
    fun screenshotPathsKeepTheExistingLayout() {
        writeBaseline(BASELINE_PATH, createImage(12, 10))
        val actual = createImage(12, 10)
        fillArea(actual, 2, 2, 4, 4, Color.RED)

        val (result, data) = comparison(settings(sessionId = 123), actual).compare()

        assertEquals(ActionStatus.BROKEN, result.getStatus())
        assertEquals(BASELINE_PATH, data.baselineImagePath)
        assertEquals(ACTUAL_PATH, data.actualImagePath)
        assertEquals(DIFF_PATH, data.diffImagePath)
        assertTrue(Files.exists(baselineFile(BASELINE_PATH)))
        assertTrue(Files.exists(actualFile(ACTUAL_PATH)))
        assertTrue(Files.exists(actualFile(DIFF_PATH)))
    }

    @Test
    fun ignoredAreasAreExpandedByConfiguredPixels() {
        val withoutExpansion = compareWithIgnoredArea(expandIgnoredAreasByPixels = 0)
        val withExpansion = compareWithIgnoredArea(expandIgnoredAreasByPixels = 3)

        assertEquals(ActionStatus.BROKEN, withoutExpansion.first.getStatus())
        assertEquals(ActionStatus.PASSED, withExpansion.first.getStatus())
        assertTrue(withoutExpansion.second.mismatch)
        assertFalse(withExpansion.second.mismatch)
    }

    /**
     * Compares a white baseline with an actual image that has a red 4x4 block at (8, 8) while the
     * area (8, 8, 2, 2) is ignored: the block is larger than the ignored area, so the expansion of
     * the ignored area decides whether the difference is seen.
     */
    private fun compareWithIgnoredArea(
        expandIgnoredAreasByPixels: Int
    ): Pair<ActionResult, ImageComparisonData> {
        val dirName = "expand$expandIgnoredAreasByPixels"
        val areaActualDir = tempDir.resolve("$dirName/actual")
        val areaBaselineDir = tempDir.resolve("$dirName/baseline")
        val baseline = createImage(20, 20)
        val file = areaBaselineDir.resolve(BASELINE_PATH)
        Files.createDirectories(file.parent)
        ImageIO.write(baseline, "png", file.toFile())
        val actual = createImage(20, 20)
        fillArea(actual, 8, 8, 4, 4, Color.RED)
        val settings = settings(
            actualScreenshotDir = areaActualDir.toString(),
            baselineScreenshotDir = areaBaselineDir.toString(),
            expandIgnoredAreasByPixels = expandIgnoredAreasByPixels
        )

        return comparison(settings, actual, ignoredAreas = setOf(Coords(8, 8, 2, 2))).compare()
    }

    private fun comparison(
        settings: ImageComparisonSettings,
        image: BufferedImage,
        ignoredAreas: Set<Coords> = emptySet(),
        localizer: RecordingLocalizer = RecordingLocalizer()
    ): ImageComparison {
        val screenshotData = ScreenshotData(
            image = image,
            ignoredAreas = ignoredAreas,
            coordsToCompare = setOf(Coords(0, 0, image.width, image.height))
        )
        val storage = ScreenshotStorage(settings, TEST_ID, PARENT_ID, STEP_ID)
        return ImageComparison(storage, settings, localizer.localize, screenshotData)
    }

    private fun settings(
        actualScreenshotDir: String = actualDir.toString(),
        baselineScreenshotDir: String = baselineDir.toString(),
        saveBaselineIfMissing: Boolean = false,
        expandIgnoredAreasByPixels: Int = 0,
        allowableDifference: Int = 0,
        sessionId: Long = SESSION_ID
    ): ImageComparisonSettings {
        return ImageComparisonSettings(
            actualScreenshotDir = actualScreenshotDir,
            baselineScreenshotDir = baselineScreenshotDir,
            saveBaselineIfMissing = saveBaselineIfMissing,
            expandIgnoredAreasByPixels = expandIgnoredAreasByPixels,
            allowableDifference = allowableDifference,
            sessionId = sessionId
        )
    }

    private fun createImage(width: Int, height: Int): BufferedImage {
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_RGB)
        val graphics = image.createGraphics()
        try {
            graphics.color = Color.WHITE
            graphics.fillRect(0, 0, width, height)
        } finally {
            graphics.dispose()
        }
        return image
    }

    private fun fillArea(image: BufferedImage, x: Int, y: Int, width: Int, height: Int, color: Color) {
        val graphics = image.createGraphics()
        try {
            graphics.color = color
            graphics.fillRect(x, y, width, height)
        } finally {
            graphics.dispose()
        }
    }

    private fun baselineFile(relativePath: String): Path = baselineDir.resolve(relativePath)

    private fun actualFile(relativePath: String): Path = actualDir.resolve(relativePath)

    private fun writeBaseline(relativePath: String, image: BufferedImage) {
        val file = baselineFile(relativePath)
        Files.createDirectories(file.parent)
        ImageIO.write(image, "png", file.toFile())
    }

    private fun readImage(file: Path): BufferedImage {
        return ImageIO.read(file.toFile())
    }

    private fun deleteDirectoryContents(directory: Path) {
        if (!Files.exists(directory))
            return
        Files.walk(directory)
            .sorted(Comparator.reverseOrder<Path>())
            .filter { it != directory }
            .forEach { Files.delete(it) }
    }

    /**
     * Runs [block] with the standard output captured, so the messages of the logger can be checked.
     */
    private fun <T> captureOutput(block: () -> T): Pair<T, String> {
        val originalOut = System.out
        val captured = ByteArrayOutputStream()
        System.setOut(PrintStream(captured, true))
        try {
            return Pair(block(), captured.toString())
        } finally {
            System.setOut(originalOut)
        }
    }

    private data class LocalizationCall(val key: String, val args: List<Any?>)

    private class RecordingLocalizer {
        val calls: MutableList<LocalizationCall> = mutableListOf()

        val keys: List<String>
            get() = calls.map { it.key }

        val localize: (String, Array<out Any?>) -> String = { key, args ->
            calls += LocalizationCall(key, args.toList())
            Localization.get(key, *args)
        }
    }

    private companion object {
        const val SESSION_ID = 123L
        const val TEST_ID = "test_1"
        const val PARENT_ID = "step.1"
        const val STEP_ID = "01"
        const val BASELINE_PATH = "test_1/step_1_01.png"
        const val ACTUAL_PATH = "123/test_1/step_1_01.png"
        const val DIFF_PATH = "123/test_1/step_1_01_marked.png"
    }
}
