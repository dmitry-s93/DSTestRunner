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

package reporter.csv

import com.opencsv.CSVWriterBuilder
import config.reporter.CsvReporterConfig
import reporter.ErrorScreenshotArtifact
import reporter.ReportReceiver
import reporter.StepFinishedEvent
import utils.ImageUtils
import java.io.FileWriter
import java.nio.file.Paths


@Suppress("unused")
class CsvReporter : ReportReceiver {
    private var testId: String? = null
    private var testName: String? = null

    private val reportData: MutableList<Array<String>> = ArrayList()

    override fun setTestInfo(testId: String, testName: String) {
        this.testId = testId
        this.testName = testName
        reportData.add(arrayOf("ID", "Name", "Status", "Error"))
    }

    override fun stepFinished(event: StepFinishedEvent) {
        val message = event.message ?: ""
        val errorScreenshot = event.artifacts.filterIsInstance<ErrorScreenshotArtifact>().firstOrNull()
        if (errorScreenshot != null) {
            val encodedImage = errorScreenshot.image
            val fileName = "${event.path} ${event.name}.${encodedImage.format.fileExtension}".replace(" ", "_")
            ImageUtils().saveEncodedImage(encodedImage, Paths.get(CsvReporterConfig.reportDir, fileName).toFile())
        }
        reportData.add(arrayOf(event.path, event.name, event.status.toString(), message))
    }

    override fun quit() {
        val fileName = "$testId $testName.csv".replace(" ", "_")
        val path = Paths.get(CsvReporterConfig.reportDir, fileName)
        val writer = CSVWriterBuilder(FileWriter(path.toFile())).withSeparator('\t').build()
        writer.writeAll(reportData)
        writer.close()
    }
}
