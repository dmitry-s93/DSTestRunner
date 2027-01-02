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
import action.ImageComparisonData
import logger.Logger

/**
 * The single entry point through which a test reports the events of its steps.
 *
 * The emitter takes the receivers of the session of the current thread and calls every one of them
 * with the same event. A failure of a receiver is isolated: it is written to the log as an error
 * naming the receiver and the step or the test, and the remaining receivers still get the event.
 * Only the errors that abort the run itself (see [ReporterFailures]) are thrown to the caller.
 *
 * The event is assembled once for all the receivers: the error screenshot is encoded here, so no
 * receiver runs an encoder and the same bytes go to every receiver. The parameters of the step are
 * copied into the event, so a receiver cannot change the data of the test or of another receiver.
 */
object ReportEmitter {
    /** Sends the identifier and the name of the test to the receivers of the session. */
    fun setTestInfo(testId: String, testName: String) {
        deliver("the info of the test '$testId'") { receiver ->
            receiver.setTestInfo(testId, testName)
        }
    }

    /**
     * Sends the metadata of the test to the receivers of the session.
     *
     * The metadata is delivered to every receiver of the session by the same rule as the events of
     * the steps: a failure of one receiver is isolated, so the other receivers still get the
     * metadata and the test goes on.
     */
    fun setTestMetadata(metadata: TestMetadata) {
        deliver("the metadata of the test '${metadata.id}'") { receiver ->
            receiver.setTestMetadata(metadata)
        }
    }

    /** Sends the event of the start of a step to the receivers of the session. */
    fun stepStarted(id: String, parentId: String, name: String, startTime: Long, isContainer: Boolean) {
        val event = StepStartedEvent(id, parentId, name, startTime, isContainer)
        deliver("start of the step '${event.path}'") { receiver ->
            receiver.stepStarted(event)
        }
    }

    /** Sends the event of the finish of a step, with its result and artifacts, to the receivers. */
    fun stepFinished(
        id: String,
        parentId: String,
        name: String,
        parameters: Map<String, String>,
        actionResult: ActionResult,
        imageComparisonData: ImageComparisonData?,
        startTime: Long,
        stopTime: Long
    ) {
        val event = buildStepFinishedEvent(
            id = id,
            parentId = parentId,
            name = name,
            parameters = parameters.toMap(),
            actionResult = actionResult,
            imageComparisonData = imageComparisonData,
            startTime = startTime,
            stopTime = stopTime
        )
        deliver("finish of the step '${event.path}'") { receiver ->
            receiver.stepFinished(event)
        }
    }

    /**
     * Calls [action] for every receiver of the session, isolating a failure of one receiver: the
     * failure is logged with the class of the receiver and [target] names the event it handled.
     */
    private fun deliver(target: String, action: (ReportReceiver) -> Unit) {
        val receivers = ReporterSession.getSession()
        if (receivers.isEmpty())
            return
        receivers.forEach { receiver ->
            try {
                action(receiver)
            } catch (e: Throwable) {
                if (ReporterFailures.isCritical(e))
                    throw e
                Logger.error(
                    "Reporter '${receiver.javaClass.name}' failed to handle $target",
                    "ReportEmitter"
                )
            }
        }
    }
}
