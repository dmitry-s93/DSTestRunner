/* Copyright 2023 DSTestRunner Contributors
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

import action.ActionStatus
import action.ImageComparisonData
import config.Localization
import config.reporter.AllureReporterConfig
import logger.Logger
import org.json.JSONArray
import org.json.JSONObject
import reporter.ErrorScreenshotArtifact
import reporter.ImageComparisonArtifact
import reporter.ReportReceiver
import reporter.ReporterSession
import reporter.StepFinishedEvent
import reporter.TestMetadata
import utils.EncodedImage
import utils.ImageFormat
import utils.ImageUtils
import utils.StringUtils
import java.awt.image.BufferedImage
import java.io.FileWriter
import java.nio.charset.Charset
import java.nio.file.Paths
import java.util.*


@Suppress("unused")
class AllureReporter : ReportReceiver {
    private lateinit var testId: String
    private lateinit var testName: String
    private var startTime: Long = 0

    private var description: String? = null
    private val labels = JSONArray()
    private val links = JSONArray()
    private val steps: LinkedHashMap<String, LinkedHashMap<String, JSONObject>> = LinkedHashMap()

    private var testStatus: ActionStatus = ActionStatus.PASSED

    override fun setTestInfo(testId: String, testName: String) {
        this.testId = testId
        this.testName = testName
        this.startTime = System.currentTimeMillis()
    }

    /**
     * Reads the annotation [Allure] of the class of the test and fills the labels and the links of
     * the report.
     *
     * The levels of the hierarchy come from the annotation; when all three of them are empty, they
     * are taken from the first three levels of the suite of the test. If at least one level is set
     * in the annotation, the suite is not used at all, so the two sources are never merged. A level
     * that stays empty adds no label.
     *
     * The severity label is added only when the test carries the annotation: the default of the
     * annotation is the severity Allure assumes for a test without the label. An empty value of a
     * link gives no link.
     */
    override fun setTestMetadata(metadata: TestMetadata) {
        val allure = metadata.testClass.java.getAnnotation(Allure::class.java) ?: return
        if (allure.id.isNotEmpty())
            addLabel("AS_ID", allure.id)
        addLevelLabels(metadata.suite, allure)
        if (allure.description.isNotEmpty())
            this.description = allure.description
        addLabel("severity", allure.severity.value)
        if (allure.tmsLink.isNotEmpty())
            addLink(allure.tmsLink, type = "tms")
        if (allure.issue.isNotEmpty())
            addLink(allure.issue, type = "issue")
        allure.link.forEach { link ->
            val url = link.url.ifEmpty { null }
            val type = link.type.ifEmpty { "custom" }
            addLink(link.name, url, type)
        }
    }

    /**
     * Adds the labels of the levels of the hierarchy: the levels of the annotation when at least one
     * of them is set, otherwise the first three levels of the suite of the test.
     */
    private fun addLevelLabels(suite: List<String>, allure: Allure) {
        val explicit = listOf(allure.epic, allure.feature, allure.story)
        val levels = if (explicit.all { it.isEmpty() })
            listOf(suite.getOrNull(0), suite.getOrNull(1), suite.getOrNull(2))
        else
            explicit
        val names = listOf("epic", "feature", "story")
        names.forEachIndexed { index, name ->
            val level = levels[index]
            if (!level.isNullOrEmpty())
                addLabel(name, level)
        }
    }

    override fun stepFinished(event: StepFinishedEvent) {
        val id = event.id
        val parentId = event.parentId
        val name = event.name
        val status = event.status
        val comparison = event.artifacts.filterIsInstance<ImageComparisonArtifact>().firstOrNull()
        val errorScreenshot = event.artifacts.filterIsInstance<ErrorScreenshotArtifact>().firstOrNull()
        val step = JSONObject()
        val attachments = comparison?.let { getScreenDataAttachments(it.comparison) }
            ?: getErrorImageAttachment(errorScreenshot)
        with(step) {
            put("name", name)
            put("status", getStatus(status))
            if (status == ActionStatus.FAILED || status == ActionStatus.BROKEN) {
                put("statusDetails", getStatusDetails(event.message, event.trace))
                if (status > testStatus)
                    testStatus = status
            }
            put("stage", "finished")
            put("attachments", attachments)
            put("parameters", getParameters(event.parameters))
            put("start", event.startTime)
            put("stop", event.stopTime)
        }
        if (!steps.containsKey(parentId))
            steps[parentId] = LinkedHashMap()
        if (steps[parentId]?.containsKey("$parentId.$id") == true)
            Logger.warning("Duplicate step ID: $parentId.$id", "AllureReporter")
        steps[parentId]?.put("$parentId.$id", step)
    }

    override fun quit() {
        val stopTime = System.currentTimeMillis()
        val uuid = UUID.randomUUID()

        addLabel("thread", Thread.currentThread().name)
        addLabel("framework", "DSTestRunner")
        addLabel("language", "kotlin")

        val result = JSONObject()
        with(result) {
            put("uuid", uuid)
            put("historyId", StringUtils().md5sum(testId))
            put("fullName", "$testId $testName".replace(" ", "_"))
            put("labels", labels)
            put("links", links)
            put("name", testName)
            put("status", getStatus(testStatus))
            put("stage", "finished")
            put("description", description)
            put("steps", getSteps(testId))
            put("start", startTime)
            put("stop", stopTime)
        }
        val fileName = "$uuid-result.json"
        val path = Paths.get(AllureReporterConfig.reportDir, fileName)
        val file = FileWriter(path.toFile(), Charset.forName("UTF-8"))
        file.write(result.toString())
        file.flush()
        file.close()
    }

    private fun getSteps(id: String): JSONArray {
        val jsonArray = JSONArray()
        steps[id]?.forEach {
            val step = it.value
            step.put("steps", getSteps(it.key))
            jsonArray.put(step)
        }
        return jsonArray
    }

    private fun addLabel(name: String, value: String) {
        labels.put(
            with(JSONObject()) {
                put("name", name)
                put("value", value)
            }
        )
    }

    private fun addLink(name: String, url: String? = null, type: String) {
        links.put(
            with(JSONObject()) {
                put("name", name)
                if (url != null)
                    put("url", url)
                put("type", type)
            }
        )
    }

    private fun getStatus(result: ActionStatus): String {
        return when (result) {
            ActionStatus.PASSED -> "passed"
            ActionStatus.BROKEN -> "broken"
            ActionStatus.FAILED -> "failed"
        }
    }

    private fun getStatusDetails(message: String?, trace: String?): JSONObject {
        val statusDetails = JSONObject()
        with(statusDetails) {
            put("known", false)
            put("muted", false)
            put("flaky", false)
            put("message", message)
            put("trace", trace)
        }
        return statusDetails
    }

    private fun getParameters(parameters: Map<String, String>): JSONArray {
        val jsonArray = JSONArray()
        parameters.forEach {
            jsonArray.put(
                with(JSONObject()) {
                    put("name", it.key)
                    put("value", it.value)
                }
            )
        }
        return jsonArray
    }

    /**
     * Builds the attachment of the error screenshot of a step. The screenshot comes already encoded
     * in the event of the step, so the format of the bytes is the format of the attachment.
     */
    private fun getErrorImageAttachment(errorScreenshot: ErrorScreenshotArtifact?): JSONArray {
        val attachments = JSONArray()
        val encodedImage = errorScreenshot?.image
        if (encodedImage != null)
            attachments.put(saveAttachment(Localization.get("AllureReporter.ErrorScreenshot"), encodedImage))
        return attachments
    }

    private fun getScreenDataAttachments(imageComparisonData: ImageComparisonData): JSONArray {
        val attachments = JSONArray()
        attachments.put(attachPngImage(Localization.get("AllureReporter.ActualScreenshot"), imageComparisonData.actualImage))
        if (imageComparisonData.diffImage != null) {
            imageComparisonData.baselineImage?.let {
                attachments.put(attachPngImage(Localization.get("AllureReporter.BaselineScreenshot"), it))
            }
            imageComparisonData.diffImage?.let {
                attachments.put(attachPngImage(Localization.get("AllureReporter.DiffScreenshot"), it))
            }
        }
        return attachments
    }

    /**
     * Saves a screenshot of a comparison step. Comparison images are compared pixel by pixel and
     * keep their lossless PNG format, regardless of the configured error screenshot format.
     */
    private fun attachPngImage(name: String, image: BufferedImage): JSONObject {
        val uuid = UUID.randomUUID()
        val fileName = "$uuid-attachment.${ImageFormat.PNG.fileExtension}"
        ImageUtils().saveImage(image, Paths.get(AllureReporterConfig.reportDir, fileName).toFile())
        return createAttachment(name, fileName, ImageFormat.PNG)
    }

    private fun saveAttachment(name: String, encodedImage: EncodedImage): JSONObject {
        val uuid = UUID.randomUUID()
        val fileName = "$uuid-attachment.${encodedImage.format.fileExtension}"
        ImageUtils().saveEncodedImage(encodedImage, Paths.get(AllureReporterConfig.reportDir, fileName).toFile())
        return createAttachment(name, fileName, encodedImage.format)
    }

    private fun createAttachment(name: String, fileName: String, format: ImageFormat): JSONObject {
        return with(JSONObject()) {
            put("name", name)
            put("source", fileName)
            put("type", format.mimeType)
        }
    }
}
