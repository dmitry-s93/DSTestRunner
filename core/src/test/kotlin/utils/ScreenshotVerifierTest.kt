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
import pazone.ashot.coordinates.Coords
import java.awt.Color
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * Checks the verification of the screenshot of a step on prepared directories and images: the
 * statuses of the table of the statuses of a screenshot step, the layout of the paths of the
 * screenshots, the isolation of the verifier from the global configuration and the errors of the
 * comparison.
 *
 * The verifier is created with the settings and the localizer of the test only, so the tests run
 * without a driver, a reporter and the configuration of the run.
 */
class ScreenshotVerifierTest {
    private val tempDir: Path = Files.createTempDirectory("screenshot-verifier-test")

    private val actualDir: Path = tempDir.resolve("actual")
    private val baselineDir: Path = tempDir.resolve("baseline")

    @AfterTest
    fun deleteTempDir() {
        if (!Files.exists(tempDir))
            return
        Files.walk(tempDir).sorted(Comparator.reverseOrder<Path>()).forEach { Files.delete(it) }
    }

    @Test
    fun differenceWithinAllowableDifferenceReturnsPassed() {
        writeBaseline(BASELINE_PATH, createImage(12, 10))
        val actual = createImage(12, 10)
        fillArea(actual, 2, 2, 2, 2, Color.RED)
        val localizer = RecordingLocalizer()

        val (result, data) = verifier(settings(allowableDifference = 100), actual, localizer = localizer)
            .verify()

        assertEquals(ActionStatus.PASSED, result.getStatus())
        assertNull(result.getMessage())
        assertNull(result.getTrace())
        assertTrue(localizer.keys.isEmpty())
        assertTrue(data.isComparisonStep)
        assertFalse(data.mismatch)
        assertSame(actual, data.actualImage)
        assertEquals(ACTUAL_PATH, data.actualImagePath)
        assertNotNull(data.baselineImage)
        assertEquals(BASELINE_PATH, data.baselineImagePath)
        assertNull(data.diffImage)
        assertNull(data.diffImagePath)
        assertTrue(Files.exists(actualFile(ACTUAL_PATH)))
    }

    @Test
    fun differenceLargerThanAllowableDifferenceReturnsBrokenWithDiff() {
        writeBaseline(BASELINE_PATH, createImage(12, 10))
        val actual = createImage(12, 10)
        fillArea(actual, 2, 2, 4, 4, Color.RED)
        val localizer = RecordingLocalizer()

        val (result, data) = verifier(settings(), actual, localizer = localizer).verify()

        assertEquals(ActionStatus.BROKEN, result.getStatus())
        assertEquals(listOf("ScreenshotCompare.ActualScreenshotNotMatchBaseline"), localizer.keys)
        assertEquals("ScreenshotCompare.ActualScreenshotNotMatchBaseline", result.getMessage())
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
    fun missingBaselineWithoutSaveReturnsBroken() {
        val actual = createImage(12, 10)
        val localizer = RecordingLocalizer()

        val (result, data) = verifier(settings(saveBaselineIfMissing = false), actual, localizer = localizer)
            .verify()

        assertEquals(ActionStatus.BROKEN, result.getStatus())
        assertEquals(listOf("ScreenshotCompare.BaselineScreenshotMissing"), localizer.keys)
        assertEquals("ScreenshotCompare.BaselineScreenshotMissing", result.getMessage())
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
    fun missingBaselineWithSaveReturnsBrokenAndSavesBaseline() {
        val actual = createImage(12, 10)
        fillArea(actual, 2, 2, 4, 4, Color.RED)
        val localizer = RecordingLocalizer()

        val (result, data) = verifier(settings(saveBaselineIfMissing = true), actual, localizer = localizer)
            .verify()

        assertEquals(ActionStatus.BROKEN, result.getStatus())
        assertEquals(listOf("ScreenshotCompare.BaselineScreenshotMissingWithSave"), localizer.keys)
        assertEquals("ScreenshotCompare.BaselineScreenshotMissingWithSave", result.getMessage())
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
    fun missingScreenshotDirectoriesReturnsBroken() {
        val localizer = RecordingLocalizer()
        val actual = createImage(12, 10)
        val settings = settings(actualScreenshotDir = "", baselineScreenshotDir = "")

        val (result, data) = verifier(settings, actual, localizer = localizer).verify()

        assertEquals(ActionStatus.BROKEN, result.getStatus())
        assertEquals(listOf("ScreenshotCompare.ScreenshotPathsNotSpecified"), localizer.keys)
        assertEquals("ScreenshotCompare.ScreenshotPathsNotSpecified", result.getMessage())
        assertNull(result.getTrace())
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
    fun errorOfTheComparisonReturnsBrokenWithMessage() {
        val blockedDir = tempDir.resolve("blocked")
        Files.writeString(blockedDir, "a file in place of a directory")
        val actual = createImage(12, 10)
        val localizer = RecordingLocalizer()
        val settings = settings(actualScreenshotDir = blockedDir.toString())

        val (result, data) = verifier(settings, actual, localizer = localizer).verify()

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
    fun errorOfTheComparisonIsNotCaught() {
        val image = object : BufferedImage(12, 10, BufferedImage.TYPE_INT_RGB) {
            override fun getSubimage(x: Int, y: Int, w: Int, h: Int): BufferedImage {
                throw AssertionError("the comparison failed")
            }
        }
        val verifier = verifier(settings(), image, ignoredAreas = setOf(Coords(2, 2, 4, 4)))

        assertFailsWith<AssertionError> { verifier.verify() }
    }

    @Test
    fun screenshotPathsKeepTheExistingLayout() {
        writeBaseline(BASELINE_PATH, createImage(12, 10))
        val actual = createImage(12, 10)
        fillArea(actual, 2, 2, 4, 4, Color.RED)

        val (result, data) = verifier(settings(sessionId = 123), actual).verify()

        assertEquals(ActionStatus.BROKEN, result.getStatus())
        assertEquals("test_1/step_1_01.png", data.baselineImagePath)
        assertEquals("123/test_1/step_1_01.png", data.actualImagePath)
        assertEquals("123/test_1/step_1_01_marked.png", data.diffImagePath)
        assertTrue(Files.exists(baselineFile(BASELINE_PATH)))
        assertTrue(Files.exists(actualFile(ACTUAL_PATH)))
        assertTrue(Files.exists(actualFile(DIFF_PATH)))
    }

    /**
     * The verifier takes the settings from the caller, so it works while the global configuration
     * holds nothing: no configuration of the run is loaded by the test.
     */
    @Test
    fun verifierUsesPassedSettings() {
        writeBaseline(BASELINE_PATH, createImage(12, 10))
        val actual = readImage(baselineFile(BASELINE_PATH))

        val (result, data) = verifier(settings(), actual).verify()

        assertEquals(ActionStatus.PASSED, result.getStatus())
        assertEquals(ACTUAL_PATH, data.actualImagePath)
        assertEquals(BASELINE_PATH, data.baselineImagePath)
        assertTrue(Files.exists(actualFile(ACTUAL_PATH)))
        assertTrue(Files.exists(baselineFile(BASELINE_PATH)))
    }

    private fun verifier(
        settings: ImageComparisonSettings,
        image: BufferedImage,
        ignoredAreas: Set<Coords> = emptySet(),
        localizer: RecordingLocalizer = RecordingLocalizer()
    ): ScreenshotVerifier {
        val screenshotData = ScreenshotData(
            image = image,
            ignoredAreas = ignoredAreas,
            coordsToCompare = setOf(Coords(0, 0, image.width, image.height))
        )
        return ScreenshotVerifier(
            StepScreenshotData(TEST_ID, PARENT_ID, STEP_ID, screenshotData),
            settings,
            localizer.localize
        )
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

    private data class LocalizationCall(val key: String, val args: List<Any?>)

    /**
     * Records the calls of the localizer. The message is the key itself, followed by the arguments
     * of the call, so a test checks the text without loading the resources of the run.
     */
    private class RecordingLocalizer {
        val calls: MutableList<LocalizationCall> = mutableListOf()

        val keys: List<String>
            get() = calls.map { it.key }

        val localize: (String, Array<out Any?>) -> String = { key, args ->
            calls += LocalizationCall(key, args.toList())
            if (args.isEmpty()) key else "$key: ${args.joinToString(" ")}"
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
