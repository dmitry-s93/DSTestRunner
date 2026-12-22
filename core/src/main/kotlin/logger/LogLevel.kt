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
 * The levels of the framework log lines in the order of increasing importance.
 *
 * [value] keeps the numeric order of the levels, [ansiColor] is the ANSI sequence that colors the
 * level in the console.
 */
enum class LogLevel(val value: Int, val ansiColor: String) {
    DEBUG(0, Color.ANSI_WHITE),
    INFO(1, Color.ANSI_BLUE),
    WARN(2, Color.ANSI_YELLOW),
    ERROR(3, Color.ANSI_RED)
}
