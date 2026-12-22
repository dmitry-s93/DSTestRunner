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

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Formatting of the values that every log line starts with: the current time and the identifier
 * of the thread.
 *
 * The formatter is created once and reused by all log lines: [DateTimeFormatter] is immutable and
 * thread-safe, so concurrent logging needs no external synchronization. Both the time and the
 * thread identifier are formatted with [Locale.ROOT], so the output does not depend on the default
 * locale of the machine.
 */
internal object LogUtils {
    private val dateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT)

    internal fun currentTime(): String {
        return LocalDateTime.now().format(dateTimeFormatter)
    }

    internal fun currentThreadId(): String {
        return "[#${String.format(Locale.ROOT, "%02d", Thread.currentThread().threadId())}]"
    }
}
