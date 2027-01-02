/* Copyright 2027 DSTestRunner Contributors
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

package reporter.allure

import config.MainConfig
import config.reporter.AllureReporterConfig
import org.json.JSONArray
import org.json.JSONObject
import reporter.ReportReceiver
import reporter.ReportEmitter
import reporter.ReporterSession
import reporter.TestMetadata
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Checks the annotation [Allure] as [AllureReporter] reads it: the labels and the links of the
 * report, the levels taken from the annotation, the fallback to the suite of the test and the
 * prohibition of a partial merge of the two sources.
 *
 * The reporter writes the result of the test when the session is closed, so the test reads the file
 * of the result of the report and checks its labels and links.
 */
class AllureMetadataTest {
    private val tempDir: Path = Files.createTempDirectory("allure-metadata-test")

    @AfterTest
    fun restoreState() {
        Thread.interrupted()
        if (Files.exists(tempDir))
            Files.walk(tempDir).sorted(Comparator.reverseOrder<Path>()).forEach { Files.delete(it) }
    }

    // --- The shape of the annotations ---

    @Test
    fun allureAnnotationHasTheExpectedParametersAndDefaults() {
        val defaults = mapOf(
            "id" to "",
            "epic" to "",
            "feature" to "",
            "story" to "",
            "description" to "",
            "severity" to SeverityLevel.NORMAL,
            "tmsLink" to "",
            "issue" to ""
        )
        defaults.forEach { (name, value) ->
            assertEquals(
                value,
                Allure::class.java.getDeclaredMethod(name).defaultValue,
                "The default of $name of @Allure"
            )
        }
        assertTrue(
            Allure::class.constructors.first().parameters.first { it.name == "link" }.isVararg,
            "The link parameter of @Allure must be vararg"
        )
        assertEquals("", AllureLink::class.java.getDeclaredMethod("url").defaultValue)
        assertEquals("custom", AllureLink::class.java.getDeclaredMethod("type").defaultValue)
    }

    // --- The labels of the levels ---

    @Test
    fun levelsOfTheSuiteFillTheLabelsWhenTheAnnotationIsEmpty() {
        val result = report(SuiteOfThreeLevelsTest::class, listOf("A", "B", "C"))

        assertEquals(listOf("epic=A", "feature=B", "story=C"), labels(result, "epic", "feature", "story"))
    }

    @Test
    fun suiteOfTwoLevelsGivesTwoLabelsAndNoStory() {
        val result = report(SuiteOfTwoLevelsTest::class, listOf("A", "B"))

        assertEquals(listOf("epic=A", "feature=B"), labels(result, "epic", "feature", "story"))
    }

    @Test
    fun testWithoutTheSuiteAndWithEmptyAnnotationHasNoLevelLabels() {
        val result = report(TestWithoutLevels::class, emptyList())

        assertTrue(
            labels(result, "epic", "feature", "story").isEmpty(),
            "A test without the levels must have no level labels: ${labels(result, "epic", "feature", "story")}"
        )
    }

    @Test
    fun epicOfTheAnnotationSuppressesTheLevelsOfTheSuite() {
        val result = report(EpicInAnnotationTest::class, listOf("A", "B", "C"))

        assertEquals(
            listOf("epic=Explicit"),
            labels(result, "epic", "feature", "story"),
            "The suite must not be merged into the levels of the annotation"
        )
    }

    @Test
    fun storyOfTheAnnotationSuppressesTheLevelsOfTheSuite() {
        val result = report(StoryInAnnotationTest::class, listOf("A", "B", "C"))

        assertEquals(
            listOf("story=Explicit"),
            labels(result, "epic", "feature", "story"),
            "The suite must not be merged into the levels of the annotation"
        )
    }

    @Test
    fun levelsOfTheAnnotationAreUsedAsTheyAreWritten() {
        val result = report(AllLevelsInAnnotationTest::class, listOf("A", "B", "C"))

        assertEquals(listOf("epic=X", "feature=Y", "story=Z"), labels(result, "epic", "feature", "story"))
    }

    // --- The other parameters of the annotation ---

    @Test
    fun severityDefaultsToNormal() {
        val result = report(SuiteOfThreeLevelsTest::class, listOf("A", "B", "C"))

        assertEquals(listOf("severity=normal"), labels(result, "severity"))
    }

    @Test
    fun explicitSeverityOverridesTheDefault() {
        val result = report(SeverityTest::class, emptyList())

        assertEquals(listOf("severity=blocker"), labels(result, "severity"))
    }

    @Test
    fun identifierDescriptionAndLinksOfTheAnnotationReachTheReport() {
        val result = report(LinksTest::class, emptyList())

        assertEquals(listOf("AS_ID=101"), labels(result, "AS_ID"))
        assertEquals("The description of the test", result.getString("description"))
        val links = result.getJSONArray("links")
        assertEquals(3, links.length(), "The report must carry the three links: $links")
        assertEquals("tms", links.getJSONObject(0).getString("type"))
        assertEquals("TEST-1", links.getJSONObject(0).getString("name"))
        assertEquals("issue", links.getJSONObject(1).getString("type"))
        assertEquals("BUG-1", links.getJSONObject(1).getString("name"))
        assertEquals("custom", links.getJSONObject(2).getString("type"))
        assertEquals("The link", links.getJSONObject(2).getString("name"))
        assertEquals("https://example.org", links.getJSONObject(2).getString("url"))
    }

    @Test
    fun emptyLinkTypeGivesTheCustomType() {
        val result = report(EmptyLinkTypeTest::class, emptyList())

        val links = result.getJSONArray("links")
        assertEquals(1, links.length(), "The report must carry the link: $links")
        assertEquals("custom", links.getJSONObject(0).getString("type"))
        assertTrue(
            !links.getJSONObject(0).has("url"),
            "A link without an address must have no url: ${links.getJSONObject(0)}"
        )
    }

    @Test
    fun emptyValuesGiveNoLabelsAndNoLinks() {
        val result = report(EmptyValuesTest::class, emptyList())

        assertTrue(labels(result, "AS_ID").isEmpty(), "An empty identifier must give no label")
        assertEquals("", result.optString("description", ""), "An empty description must give no text")
        assertEquals(0, result.getJSONArray("links").length(), "An empty link list must give no link")
        assertEquals(
            listOf("severity=normal"),
            labels(result, "severity"),
            "The severity has a default and is always reported"
        )
    }

    @Test
    fun testWithoutTheAnnotationHasNoLabelsOfTheReporter() {
        val result = report(TestWithoutAnnotation::class, listOf("A", "B", "C"))

        assertTrue(
            labels(result, "epic", "feature", "story", "AS_ID", "severity").isEmpty(),
            "A test without the annotation carries no labels of Allure: " +
                "${labels(result, "epic", "feature", "story", "AS_ID", "severity")}"
        )
    }

    // --- Support ---

    /**
     * Runs the reporter with the metadata of the given class and returns the result of the report.
     *
     * The reporter writes the file of the result when the session is closed, so the metadata is sent
     * inside the session and the file is read after the session is closed.
     */
    private fun report(testClass: kotlin.reflect.KClass<*>, suite: List<String>): JSONObject {
        val metadata = TestMetadata(
            id = "TEST_ALLURE",
            name = "Allure metadata test",
            suite = suite,
            tags = emptyList(),
            testClass = testClass
        )
        val previousReporters = MainConfig.reporterImpl.toList()
        MainConfig.reporterImpl.clear()
        MainConfig.reporterImpl.add(AllureReporter::class.java.name)
        AllureReporterConfig.load(
            JSONObject().put("AllureReporter", JSONObject().put("reportDir", tempDir.toString()))
        )
        AllureReporterConfig.prepare()
        ReporterSession.createSession()
        try {
            ReportEmitter.setTestInfo(metadata.id, metadata.name)
            ReportEmitter.setTestMetadata(metadata)
        } finally {
            ReporterSession.closeSession()
            MainConfig.reporterImpl.clear()
            MainConfig.reporterImpl.addAll(previousReporters)
        }
        val files = Files.list(tempDir).use { stream -> stream.toList() }
        val result = assertNotNull(
            files.firstOrNull { it.fileName.toString().endsWith("-result.json") },
            "The reporter must write the result of the test: $files"
        )
        return JSONObject(Files.readString(result))
    }

    /** Returns the labels with the given names as `name=value` lines, in the order of the report. */
    private fun labels(result: JSONObject, vararg names: String): List<String> {
        val labels: JSONArray = result.getJSONArray("labels")
        val res = mutableListOf<String>()
        names.forEach { name ->
            for (i in 0 until labels.length()) {
                val label = labels.getJSONObject(i)
                if (label.getString("name") == name)
                    res.add("$name=${label.getString("value")}")
            }
        }
        return res
    }
}

/** A test with a suite of three levels and an empty annotation. */
@Allure
private class SuiteOfThreeLevelsTest

/** A test with a suite of two levels and an empty annotation. */
@Allure
private class SuiteOfTwoLevelsTest

/** A test without a suite and with an empty annotation. */
@Allure
private class TestWithoutLevels

/** A test whose annotation sets the epic: the suite must not be used. */
@Allure(epic = "Explicit")
private class EpicInAnnotationTest

/** A test whose annotation sets the story: the suite must not be used. */
@Allure(story = "Explicit")
private class StoryInAnnotationTest

/** A test whose annotation sets all the levels. */
@Allure(epic = "X", feature = "Y", story = "Z")
private class AllLevelsInAnnotationTest

/** A test with an explicit severity. */
@Allure(severity = SeverityLevel.BLOCKER)
private class SeverityTest

/** A test with the identifier, the description and the links of the three kinds. */
@Allure(
    id = "101",
    description = "The description of the test",
    tmsLink = "TEST-1",
    issue = "BUG-1",
    link = [AllureLink("The link", "https://example.org", "custom")]
)
private class LinksTest

/** A test whose link has an empty type and no address. */
@Allure(link = [AllureLink("The link without a type", type = "")])
private class EmptyLinkTypeTest

/** A test whose annotation leaves every value empty. */
@Allure
private class EmptyValuesTest

/** A test without the annotation of Allure. */
private class TestWithoutAnnotation
