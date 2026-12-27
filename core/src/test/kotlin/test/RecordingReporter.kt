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

import action.ActionResult
import action.ActionStatus
import action.ImageComparisonData
import reporter.Reporter
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * A reporter that keeps the steps it receives, so a test can check the report of a test without a
 * real backend of the reports.
 *
 * The reporter is created by [reporter.ReporterFactory] by the class name, so it has a no-arg
 * constructor. The instances are registered by the identifier of the test, so the test that runs in
 * its own thread finds the reporter of its own session.
 */
class RecordingReporter : Reporter {
    data class StepRecord(
        val id: String,
        val parentId: String,
        val name: String,
        val parameters: Map<String, String>,
        val status: ActionStatus,
        val startTime: Long,
        val stopTime: Long
    ) {
        /** The full path of the step: the path of the container and the identifier of the step. */
        val path: String
            get() = "$parentId.$id"
    }

    val steps: MutableList<StepRecord> = CopyOnWriteArrayList()

    @Volatile
    var testId: String? = null

    @Volatile
    var testName: String? = null

    @Volatile
    var closed: Boolean = false

    override fun setTestInfo(testId: String, testName: String) {
        this.testId = testId
        this.testName = testName
        instances[testId] = this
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
        steps.add(StepRecord(id, parentId, name, parameters, actionResult.getStatus(), startTime, stopTime))
    }

    override fun quit() {
        closed = true
    }

    /** The paths of the reported steps in the order they were reported. */
    fun paths(): List<String> = steps.map { it.path }

    /** The reported step with the given path. */
    fun step(path: String): StepRecord? = steps.firstOrNull { it.path == path }

    companion object {
        /** The reporters of the sessions that are not closed yet, by the identifier of the test. */
        val instances: ConcurrentHashMap<String, RecordingReporter> = ConcurrentHashMap()

        /** Returns the reporter of the session that serves the test with the given identifier. */
        fun forTest(testId: String): RecordingReporter {
            return instances[testId]
                ?: throw AssertionError("The session of the test $testId did not register a reporter")
        }

        /**
         * Forgets the reporters of the sessions that are already closed. The reporters of the
         * sessions that are still open, for example the session of another thread, are kept.
         */
        fun forgetClosed() {
            instances.values.removeIf { it.closed }
        }
    }
}
