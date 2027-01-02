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

/**
 * A receiver of the report of a test: a backend that writes the results of a run.
 *
 * The receiver gets the identifier and the name of the test, the events of the steps and is closed
 * when the test ends. A receiver is created by [ReporterFactory] from the class name listed in
 * `Main.reporterImpl`, so it must have a no-argument constructor.
 *
 * A receiver is called through [ReportEmitter] only: the emitter isolates the failures of one
 * receiver, so a receiver that throws does not stop the test and does not take the event away from
 * the other receivers.
 */
interface ReportReceiver {
    /** Receives the identifier and the name of the test that is about to run. */
    fun setTestInfo(testId: String, testName: String)

    /**
     * Receives the metadata of the test that is about to run: its identity, the path of its suite,
     * its tags and its class.
     *
     * A receiver is not obliged to react to the metadata: the default implementation does nothing.
     * The class of the test comes with the metadata, so a receiver that maps the test to its own
     * system of the reports reads the annotations of that system itself.
     */
    fun setTestMetadata(metadata: TestMetadata) {}

    /**
     * Receives the event of the start of a step.
     *
     * A receiver is not obliged to react to this event: the default implementation does nothing.
     */
    fun stepStarted(event: StepStartedEvent) {}

    /** Receives the event of the finish of a step with its result and the artifacts it collected. */
    fun stepFinished(event: StepFinishedEvent)

    /** Finishes the work of the receiver: the test is over. */
    fun quit()
}
