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
 * Decides which failures of a receiver of the reports are isolated and which ones abort the run.
 *
 * An error of the virtual machine, an error of the linkage of classes, the death of a thread and an
 * error of a method that is not implemented mean that neither the test nor the run can go on: they
 * are thrown to the caller and the test is aborted at that point. Every other error of a receiver
 * is caught, written to the log and the remaining receivers still get the event.
 */
internal object ReporterFailures {
    /**
     * Returns true when [error] aborts the run instead of being isolated.
     */
    @Suppress("DEPRECATION")
    fun isCritical(error: Throwable): Boolean {
        return error is VirtualMachineError ||
            error is LinkageError ||
            error is ThreadDeath ||
            error is NotImplementedError
    }
}
