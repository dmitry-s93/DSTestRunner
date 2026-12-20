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

import action.ActionResult
import action.ActionStatus
import action.ImageComparisonData
import config.Localization
import config.ScreenshotConfig
import config.reporter.AllureReporterConfig
import logger.Logger
import org.json.JSONArray
import org.json.JSONObject
import reporter.Reporter
import reporter.ReporterSession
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
class AllureReporter : Reporter {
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

    override fun addStep(
        id: String,
        parentId: String,
        name: String,
        parameters: HashMap<String, String>,
        actionResult: ActionResult,
        imageComparisonData: ImageComparisonData?,
        startTime: Long,
        stopTime: Long
    ) {
        val step = JSONObject()
        val status = actionResult.getStatus()
        val attachments = imageComparisonData?.let { getScreenDataAttachments(it) } ?: getErrorImageAttachment(actionResult, "$parentId.$id")
        imageComparisonData?.let { imagesData ->
            imagesData.actualImagePath?.let { parameters["actualImagePath"] = it }
            imagesData.baselineImagePath?.let {  parameters["baselineImagePath"] = it }
            imagesData.diffImagePath?.let { parameters["diffImagePath"] = it }
        }
        with(step) {
            put("name", name)
            put("status", getStatus(status))
            if (status == ActionStatus.FAILED || status == ActionStatus.BROKEN) {
                put("statusDetails", getStatusDetails(actionResult))
                if (status > testStatus)
                    testStatus = status
            }
            put("stage", "finished")
            put("attachments", attachments)
            put("parameters", getParameters(parameters))
            put("start", startTime)
            put("stop", stopTime)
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

    fun epic(name: String) {
        addLabel("epic", name)
    }

    fun feature(name: String) {
        addLabel("feature", name)
    }

    fun story(name: String) {
        addLabel("story", name)
    }

    fun severity(severity: SeverityLevel) {
        addLabel("severity", severity.value)
    }

    fun description(description: String) {
        this.description = description
    }

    fun link(name: String, url: String? = null, type: String? = null) {
        var linkType = type
        if (linkType.isNullOrEmpty())
            linkType = "custom"
        addLink(name, url, linkType)
    }

    fun tmsLink(value: String) {
        addLink(value, type = "tms")
    }

    fun issue(value: String) {
        addLink(value, type = "issue")
    }

    fun allureId(value: String) {
        addLabel("AS_ID", value)
    }

    private fun getStatus(result: ActionStatus): String {
        return when (result) {
            ActionStatus.PASSED -> "passed"
            ActionStatus.BROKEN -> "broken"
            ActionStatus.FAILED -> "failed"
        }
    }

    private fun getStatusDetails(result: ActionResult): JSONObject {
        val statusDetails = JSONObject()
        with(statusDetails) {
            put("known", false)
            put("muted", false)
            put("flaky", false)
            put("message", result.getMessage())
            put("trace", result.getTrace())
        }
        return statusDetails
    }

    private fun getParameters(parameters: HashMap<String, String>): JSONArray {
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

    private fun getErrorImageAttachment(actionResult: ActionResult, stepId: String): JSONArray {
        val attachments = JSONArray()
        val errorImage = actionResult.getErrorImage()
        if (errorImage != null) {
            val encodedImage = ImageUtils().encodeErrorScreenshot(
                errorImage,
                ScreenshotConfig.errorScreenshotFormat,
                ScreenshotConfig.errorScreenshotQuality,
                stepId
            )
            if (encodedImage != null)
                attachments.put(saveAttachment(Localization.get("AllureReporter.ErrorScreenshot"), encodedImage))
        }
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

fun allure(function: AllureReporter.() -> Unit) {
    ReporterSession.getSession().forEach { session ->
        if (session is AllureReporter) {
            function.invoke(session)
        }
    }
}