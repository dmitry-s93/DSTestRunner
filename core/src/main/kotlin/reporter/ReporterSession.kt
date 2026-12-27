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

package reporter

import config.MainConfig
import logger.Logger
import java.lang.reflect.InvocationTargetException

/**
 * The receivers of the reports of the current thread.
 *
 * Every test runs in its own thread and gets its own set of the receivers, so the receivers of
 * different tests do not share state. The session is created before the test starts and closed
 * after it ends; a thread that asks for the session before it is created gets an empty list.
 *
 * A receiver that cannot be created is skipped: the failure is written to the log and the other
 * receivers of the session still work. The failures of the receivers are isolated by the same rule
 * as in [ReportEmitter]: the errors that abort the run itself are thrown to the caller.
 */
class ReporterSession {
    companion object {
        private val reporterSessions = ThreadLocal<List<ReportReceiver>>()

        @Synchronized
        fun createSession() {
            val reporters: MutableList<ReportReceiver> = mutableListOf()
            MainConfig.reporterImpl.forEach {
                try {
                    reporters.add(ReporterFactory().createReporter(it))
                } catch (e: Throwable) {
                    // The constructor is called by reflection, so a failure of the receiver comes
                    // wrapped into an InvocationTargetException: the rule is applied to the
                    // failure of the receiver itself.
                    val failure = (e as? InvocationTargetException)?.targetException ?: e
                    if (ReporterFailures.isCritical(failure))
                        throw failure
                    Logger.error("Failed to create reporter session for '$it'", "createSession")
                }
            }
            if (reporters.isEmpty()) {
                Logger.error("Test results will not be saved", "createSession")
            }
            reporterSessions.set(reporters)
        }

        /**
         * Returns the receivers of the session of the current thread, or an empty list when the
         * session has not been created: a test that runs without the reports still runs.
         */
        fun getSession(): List<ReportReceiver> {
            val sessions = reporterSessions.get()
            if (sessions == null) {
                Logger.error("Reporter session not created", "getSession")
                return emptyList()
            }
            return sessions
        }

        fun closeSession() {
            val sessions = reporterSessions.get()
            if (sessions != null) {
                var criticalError: Throwable? = null
                sessions.forEach { session ->
                    try {
                        session.quit()
                    } catch (e: Throwable) {
                        if (ReporterFailures.isCritical(e)) {
                            // The session is still closed and the other receivers are finished,
                            // then the error that aborts the run is thrown to the caller.
                            if (criticalError == null)
                                criticalError = e
                        } else {
                            Logger.error(
                                "Failed to close reporter session for '${session.javaClass.name}'",
                                "closeSession"
                            )
                        }
                    }
                }
                reporterSessions.set(null)
                criticalError?.let { throw it }
            } else {
                Logger.warning("Reporter session not created", "closeSession")
            }
        }
    }
}
