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

package reporter

import action.ActionResult
import action.ActionStatus
import action.ImageComparisonData
import config.ScreenshotConfig
import utils.EncodedImage
import utils.ImageUtils
import java.util.Collections

/**
 * An artifact of a step: the data that comes with the step beyond its result.
 *
 * The set of the artifacts is open: a receiver picks the types it knows and ignores the elements of
 * the other types without a word, so a new kind of the data of a step is added without a change of
 * the contract and without a change of the existing receivers.
 */
interface StepArtifact

/** The error screenshot of a step, already encoded in the format it is stored in. */
class ErrorScreenshotArtifact(val image: EncodedImage) : StepArtifact

/** The images and the paths of the screenshot comparison of a step. */
class ImageComparisonArtifact(val comparison: ImageComparisonData) : StepArtifact

/**
 * The event of the start of a step.
 *
 * The parameters of a step are not a part of this event: the parameters of an atomic step are known
 * only after its action has run.
 */
class StepStartedEvent(
    val id: String,
    /** The path of the container of the step: the identifier of the test and the identifiers of the parent steps. */
    val parentId: String,
    val name: String,
    val startTime: Long,
    /** True for a composite step, false for an atomic step. */
    val isContainer: Boolean
) {
    /** The full path of the step: the path of the container and the identifier of the step. */
    val path: String
        get() = "$parentId.$id"
}

/**
 * The event of the finish of a step: its result, its times and the artifacts collected by the step.
 *
 * The message and the trace are the fields of the event, not the artifacts: every receiver stores
 * them in its own way.
 */
class StepFinishedEvent(
    val id: String,
    val parentId: String,
    val name: String,
    val parameters: Map<String, String>,
    val status: ActionStatus,
    val message: String?,
    val trace: String?,
    val startTime: Long,
    val stopTime: Long,
    val artifacts: List<StepArtifact>
) {
    /** The full path of the step: the path of the container and the identifier of the step. */
    val path: String
        get() = "$parentId.$id"
}

/**
 * Assembles the event of the finish of a step from the data of the step.
 *
 * The error screenshot is encoded here, once for the whole step: every receiver gets the same
 * [EncodedImage] and runs no encoder itself. The format and the quality of the screenshot come from
 * the configuration of the screenshots, which is read here and nowhere else in the layer of the
 * reports.
 */
internal fun buildStepFinishedEvent(
    id: String,
    parentId: String,
    name: String,
    parameters: Map<String, String>,
    actionResult: ActionResult,
    imageComparisonData: ImageComparisonData?,
    startTime: Long,
    stopTime: Long
): StepFinishedEvent {
    val artifacts = mutableListOf<StepArtifact>()
    if (imageComparisonData != null)
        artifacts.add(ImageComparisonArtifact(imageComparisonData))
    val errorImage = actionResult.getErrorImage()
    if (errorImage != null) {
        val encodedImage = ImageUtils().encodeErrorScreenshot(
            errorImage,
            ScreenshotConfig.errorScreenshotFormat,
            ScreenshotConfig.errorScreenshotQuality,
            "$parentId.$id"
        )
        if (encodedImage != null)
            artifacts.add(ErrorScreenshotArtifact(encodedImage))
    }
    return StepFinishedEvent(
        id = id,
        parentId = parentId,
        name = name,
        // The parameters are copied and made read-only, so a receiver cannot change the parameters
        // of the test nor the event that the other receivers get.
        parameters = Collections.unmodifiableMap(LinkedHashMap(parameters)),
        status = actionResult.getStatus(),
        message = actionResult.getMessage(),
        trace = actionResult.getTrace(),
        startTime = startTime,
        stopTime = stopTime,
        artifacts = artifacts
    )
}
