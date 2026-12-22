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

package logger

/**
 * Prints the lines of the framework to the console.
 *
 * A line is printed only when its level is not lower than [level]; the line carries the current
 * time, the identifier of the thread, the colored level, the optional source in square brackets
 * and the text.
 */
object Logger {
    /**
     * The minimum level of the framework lines: lines of a lower level are not printed.
     *
     * The property is volatile: the level is changed by the configuration loader and by the tests
     * while the lines are written from the test threads, so a change made in one thread must be
     * visible to the other threads without additional synchronization.
     */
    @Volatile var level: LogLevel = LogLevel.INFO

    fun debug(logText: String, logSource: String? = null) {
        printLog(logText, LogLevel.DEBUG, logSource)
    }

    fun info(logText: String, logSource: String? = null) {
        printLog(logText, LogLevel.INFO, logSource)
    }

    fun warning(logText: String, logSource: String? = null) {
        printLog(logText, LogLevel.WARN, logSource)
    }

    fun error(logText: String, logSource: String? = null) {
        printLog(logText, LogLevel.ERROR, logSource)
    }

    private fun printLog(logText: String, logLevel: LogLevel, logSource: String?) {
        if (level.value > logLevel.value)
            return

        val source = logSource?.let { "[$it] " }.orEmpty()
        println(
            "${LogUtils.currentTime()} ${LogUtils.currentThreadId()} ${logLevel.ansiColor}$logLevel --> $source$logText${Color.ANSI_RESET}"
        )
    }
}
