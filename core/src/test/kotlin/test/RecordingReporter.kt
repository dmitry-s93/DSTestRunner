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

package test

import action.ActionStatus
import reporter.ReportReceiver
import reporter.StepArtifact
import reporter.StepFinishedEvent
import reporter.StepStartedEvent
import reporter.TestMetadata
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * A receiver of the reports that keeps the events of the steps it receives, so a test can check
 * the report of a test without a real backend of the reports.
 *
 * The receiver is created by [reporter.ReporterFactory] by the class name, so it has a no-arg
 * constructor. The instances are registered by the identifier of the test, so the test that runs in
 * its own thread finds the receiver of its own session.
 */
class RecordingReporter : ReportReceiver {
    /** The event of the start of a step as the receiver got it. */
    data class StartRecord(
        val id: String,
        val parentId: String,
        val name: String,
        val startTime: Long,
        val isContainer: Boolean
    ) {
        /** The full path of the step: the path of the container and the identifier of the step. */
        val path: String
            get() = "$parentId.$id"
    }

    /** The event of the finish of a step as the receiver got it. */
    data class StepRecord(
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

    /** The events of the finish of the steps, in the order they were received. */
    val steps: MutableList<StepRecord> = CopyOnWriteArrayList()

    /** The events of the start of the steps, in the order they were received. */
    val starts: MutableList<StartRecord> = CopyOnWriteArrayList()

    /** The events of the steps as the receiver got them: `start:<path>` and `finish:<path>`. */
    val events: MutableList<String> = CopyOnWriteArrayList()

    @Volatile
    var testId: String? = null

    @Volatile
    var testName: String? = null

    /** The metadata of the test as the receiver got it. */
    @Volatile
    var metadata: TestMetadata? = null

    @Volatile
    var closed: Boolean = false

    override fun setTestInfo(testId: String, testName: String) {
        this.testId = testId
        this.testName = testName
        instances[testId] = this
    }

    override fun setTestMetadata(metadata: TestMetadata) {
        this.metadata = metadata
    }

    override fun stepStarted(event: StepStartedEvent) {
        starts.add(StartRecord(event.id, event.parentId, event.name, event.startTime, event.isContainer))
        events.add("start:${event.path}")
    }

    override fun stepFinished(event: StepFinishedEvent) {
        steps.add(
            StepRecord(
                event.id,
                event.parentId,
                event.name,
                event.parameters,
                event.status,
                event.message,
                event.trace,
                event.startTime,
                event.stopTime,
                event.artifacts
            )
        )
        events.add("finish:${event.path}")
    }

    override fun quit() {
        closed = true
    }

    /** The paths of the reported steps in the order they were reported. */
    fun paths(): List<String> = steps.map { it.path }

    /** The reported step with the given path. */
    fun step(path: String): StepRecord? = steps.firstOrNull { it.path == path }

    /** The start event of the step with the given path. */
    fun start(path: String): StartRecord? = starts.firstOrNull { it.path == path }

    companion object {
        /** The receivers of the sessions that are not closed yet, by the identifier of the test. */
        val instances: ConcurrentHashMap<String, RecordingReporter> = ConcurrentHashMap()

        /** Returns the receiver of the session that serves the test with the given identifier. */
        fun forTest(testId: String): RecordingReporter {
            return instances[testId]
                ?: throw AssertionError("The session of the test $testId did not register a reporter")
        }

        /**
         * Forgets the receivers of the sessions that are already closed. The receivers of the
         * sessions that are still open, for example the session of another thread, are kept.
         */
        fun forgetClosed() {
            instances.values.removeIf { it.closed }
        }
    }
}
