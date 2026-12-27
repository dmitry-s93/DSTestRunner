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

/**
 * Decides which errors thrown by the code of a test are handled as a broken step and which ones
 * abort the test.
 *
 * An error of the virtual machine, an error of the linkage of classes, the death of a thread and an
 * error of a driver method that is not implemented mean that neither the test nor the run can go
 * on: they are thrown to the caller and the test is aborted at that point. Every other error is
 * caught and reported as a broken step.
 */
internal object StepErrors {
    /**
     * Returns true when [error] aborts the test instead of being reported as a broken step.
     */
    @Suppress("DEPRECATION")
    fun isCritical(error: Throwable): Boolean {
        return error is VirtualMachineError ||
            error is LinkageError ||
            error is ThreadDeath ||
            error is NotImplementedError
    }

    /**
     * Restores the interrupt flag of the current thread, so the caller that handles an
     * [InterruptedException] still sees that the thread was interrupted.
     */
    fun restoreInterrupt(error: Throwable) {
        if (error is InterruptedException)
            Thread.currentThread().interrupt()
    }
}
