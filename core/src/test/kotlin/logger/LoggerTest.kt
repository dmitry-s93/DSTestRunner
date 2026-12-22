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

package logger

import action.ActionResult
import action.ActionStatus
import config.MainConfig
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.text.SimpleDateFormat
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LoggerTest {
    private val defaultLocale: Locale = Locale.getDefault()

    @AfterTest
    fun restoreState() {
        Logger.level = LogLevel.INFO
        Locale.setDefault(defaultLocale)
    }

    @Test
    fun frameworkLinesMatchTheExistingFormat() {
        Logger.level = LogLevel.DEBUG

        val (_, output) = captureOutput {
            Logger.debug("debug text", "Probe")
            Logger.info("info text", "Probe")
            Logger.warning("warn text", "Probe")
            Logger.error("error text")
        }

        val lines = output.lines().filter { it.isNotEmpty() }
        assertEquals(4, lines.size)
        assertEquals(
            "${Color.ANSI_WHITE}DEBUG --> [Probe] debug text${Color.ANSI_RESET}",
            bodyOf(lines[0])
        )
        assertEquals(
            "${Color.ANSI_BLUE}INFO --> [Probe] info text${Color.ANSI_RESET}",
            bodyOf(lines[1])
        )
        assertEquals(
            "${Color.ANSI_YELLOW}WARN --> [Probe] warn text${Color.ANSI_RESET}",
            bodyOf(lines[2])
        )
        assertEquals(
            "${Color.ANSI_RED}ERROR --> error text${Color.ANSI_RESET}",
            bodyOf(lines[3])
        )
        assertTrue(lines.all { LINE_PATTERN.matches(it) })
    }

    @Test
    fun emptySourceAddsNoExtraSpace() {
        val (_, output) = captureOutput { Logger.error("error text") }

        val line = output.trimEnd('\n')
        assertEquals("${Color.ANSI_RED}ERROR --> error text${Color.ANSI_RESET}", bodyOf(line))
        assertFalse(line.contains(" -->  "))
    }

    @Test
    fun stepLinesMatchTheExistingFormat() {
        val (_, output) = captureOutput {
            TestLogger.log("01", "TEST_01", "Clicking on the element \"Login\"", ActionResult(ActionStatus.PASSED))
            TestLogger.log("02", "TEST_01", "Failed step", ActionResult(ActionStatus.FAILED, "some message"))
            TestLogger.log("03", "TEST_01", "Failed step without message", ActionResult(ActionStatus.FAILED))
            TestLogger.log("04", "TEST_01", "Broken step", ActionResult(ActionStatus.BROKEN))
        }

        val lines = output.split("\n")
        assertEquals(6, lines.size)
        assertEquals(
            "${Color.ANSI_BRIGHT_GREEN}PASSED${Color.ANSI_RESET} --> " +
                "${Color.ANSI_BRIGHT_CYAN}TEST_01.01${Color.ANSI_RESET} : " +
                "${Color.ANSI_BRIGHT_CYAN}Clicking on the element \"Login\"${Color.ANSI_RESET}",
            bodyOf(lines[0])
        )
        assertEquals(
            "${Color.ANSI_BRIGHT_RED}FAILED${Color.ANSI_RESET} --> " +
                "${Color.ANSI_BRIGHT_CYAN}TEST_01.02${Color.ANSI_RESET} : " +
                "${Color.ANSI_BRIGHT_CYAN}Failed step${Color.ANSI_RESET}",
            bodyOf(lines[1])
        )
        assertEquals("${Color.ANSI_BRIGHT_RED}some message${Color.ANSI_RESET}", lines[2])
        assertEquals(
            "${Color.ANSI_BRIGHT_RED}FAILED${Color.ANSI_RESET} --> " +
                "${Color.ANSI_BRIGHT_CYAN}TEST_01.03${Color.ANSI_RESET} : " +
                "${Color.ANSI_BRIGHT_CYAN}Failed step without message${Color.ANSI_RESET}",
            bodyOf(lines[3])
        )
        assertEquals(
            "${Color.ANSI_BRIGHT_YELLOW}BROKEN${Color.ANSI_RESET} --> " +
                "${Color.ANSI_BRIGHT_CYAN}TEST_01.04${Color.ANSI_RESET} : " +
                "${Color.ANSI_BRIGHT_CYAN}Broken step${Color.ANSI_RESET}",
            bodyOf(lines[4])
        )
        assertEquals("", lines[5])
    }

    @Test
    fun levelFiltersFrameworkLinesOnly() {
        Logger.level = LogLevel.WARN

        val (_, warnOutput) = captureOutput {
            Logger.debug("debug text", "Probe")
            Logger.info("info text", "Probe")
            Logger.warning("warn text", "Probe")
        }

        val warnLines = warnOutput.lines().filter { it.isNotEmpty() }
        assertEquals(1, warnLines.size)
        assertEquals(
            "${Color.ANSI_YELLOW}WARN --> [Probe] warn text${Color.ANSI_RESET}",
            bodyOf(warnLines[0])
        )

        Logger.level = LogLevel.ERROR

        val (_, output) = captureOutput {
            Logger.debug("debug text", "Probe")
            Logger.info("info text", "Probe")
            Logger.warning("warn text", "Probe")
            TestLogger.log("01", "TEST_01", "Step", ActionResult(ActionStatus.PASSED))
            Logger.error("error text", "Probe")
        }

        val lines = output.lines().filter { it.isNotEmpty() }
        assertEquals(2, lines.size)
        assertEquals(
            "${Color.ANSI_BRIGHT_GREEN}PASSED${Color.ANSI_RESET} --> " +
                "${Color.ANSI_BRIGHT_CYAN}TEST_01.01${Color.ANSI_RESET} : " +
                "${Color.ANSI_BRIGHT_CYAN}Step${Color.ANSI_RESET}",
            bodyOf(lines[0])
        )
        assertEquals(
            "${Color.ANSI_RED}ERROR --> [Probe] error text${Color.ANSI_RESET}",
            bodyOf(lines[1])
        )
    }

    @Test
    fun defaultLevelIsInfo() {
        assertEquals(LogLevel.INFO, Logger.level)

        val (_, output) = captureOutput {
            Logger.debug("debug text")
            Logger.info("info text")
            Logger.warning("warn text")
            Logger.error("error text")
        }

        val lines = output.lines().filter { it.isNotEmpty() }
        assertEquals(3, lines.size)
        assertEquals("${Color.ANSI_BLUE}INFO --> info text${Color.ANSI_RESET}", bodyOf(lines[0]))
        assertEquals("${Color.ANSI_YELLOW}WARN --> warn text${Color.ANSI_RESET}", bodyOf(lines[1]))
        assertEquals("${Color.ANSI_RED}ERROR --> error text${Color.ANSI_RESET}", bodyOf(lines[2]))
    }

    @Test
    fun timeFormatMatchesThePattern() {
        val before = LocalDateTime.now()
        val (_, output) = captureOutput { Logger.info("info text", "Probe") }
        val after = LocalDateTime.now()

        val line = output.trimEnd('\n')
        assertTrue(LINE_PATTERN.matches(line), "The line must match the time and thread pattern: $line")
        val timeText = line.substringBefore(" [#")
        val dateTime = LocalDateTime.parse(timeText, TIME_FORMATTER)
        assertFalse(dateTime.isBefore(before.minusSeconds(1)), "The time $dateTime is earlier than $before")
        assertFalse(dateTime.isAfter(after.plusSeconds(1)), "The time $dateTime is later than $after")
        for (locale in listOf(Locale.ENGLISH, Locale.forLanguageTag("ru"))) {
            val simpleFormat = SimpleDateFormat(TIME_PATTERN, locale)
            val parsed = simpleFormat.parse(timeText)
            assertNotNull(parsed, "The time $timeText must be parsed by SimpleDateFormat in $locale")
            assertEquals(timeText, simpleFormat.format(parsed), "The time must match SimpleDateFormat in $locale")
        }
        assertEquals(
            "${Color.ANSI_BLUE}INFO --> [Probe] info text${Color.ANSI_RESET}",
            bodyOf(line)
        )
    }

    @Test
    fun concurrentLoggingWritesWellFormedLines() {
        val threadCount = 4
        val linesPerThread = 25

        val (_, output) = captureOutput {
            val threads = (1..threadCount).map { threadNumber ->
                Thread {
                    repeat(linesPerThread) { Logger.info("text $threadNumber-$it", "Probe") }
                }
            }
            threads.forEach { it.start() }
            threads.forEach { it.join() }
        }

        val lines = output.lines().filter { it.isNotEmpty() }
        assertEquals(threadCount * linesPerThread, lines.size)
        assertTrue(lines.all { LINE_PATTERN.matches(it) }, "Every line must be well formed")
        val texts = lines.map {
            bodyOf(it).removePrefix("${Color.ANSI_BLUE}INFO --> [Probe] ").removeSuffix(Color.ANSI_RESET)
        }
        val expectedTexts = (1..threadCount).flatMap { threadNumber ->
            (0 until linesPerThread).map { "text $threadNumber-$it" }
        }
        assertEquals(expectedTexts.sorted(), texts.sorted())
    }

    @Test
    fun levelIsVisibleFromAnotherThread() {
        val ready = CountDownLatch(1)
        val finished = CountDownLatch(1)
        val seenInOther = AtomicInteger(-1)
        val infoPrinted = AtomicBoolean(true)

        val other = Thread {
            ready.await()
            seenInOther.set(Logger.level.value)
            val (_, output) = captureOutput { Logger.info("info text", "Probe") }
            infoPrinted.set(output.isNotEmpty())
            finished.countDown()
        }
        other.start()
        Logger.level = LogLevel.ERROR
        ready.countDown()
        assertTrue(finished.await(5, TimeUnit.SECONDS))
        other.join()

        assertEquals(LogLevel.ERROR.value, seenInOther.get())
        assertFalse(infoPrinted.get())

        Logger.level = LogLevel.INFO
        val (_, output) = captureOutput { Logger.info("info text", "Probe") }
        assertEquals(
            "${Color.ANSI_BLUE}INFO --> [Probe] info text${Color.ANSI_RESET}",
            bodyOf(output.trimEnd('\n'))
        )
    }

    @Test
    fun outputDoesNotDependOnDefaultLocale() {
        Locale.setDefault(Locale.ENGLISH)
        val expected = normalizedOutput()

        for (tag in listOf("ar-SA", "fa-IR", "hi-IN-u-nu-deva")) {
            Locale.setDefault(Locale.forLanguageTag(tag))
            val actual = normalizedOutput()
            assertEquals(expected, actual, "The output must not depend on the locale $tag")
        }
    }

    @Test
    fun invalidConsoleLogLevelKeepsInfo() {
        loadConfig("INFO")
        Logger.level = LogLevel.DEBUG

        val output = loadConfig("TRACE")

        assertEquals(1, MainConfig.consoleLogLevel)
        assertEquals(LogLevel.INFO, Logger.level)
        val lines = output.lines().filter { it.isNotEmpty() }
        assertEquals(2, lines.size)
        assertEquals(
            "${Color.ANSI_YELLOW}WARN --> [MainConfig] Invalid logging level specified (\"TRACE\"). " +
                "The logging level will be set to \"WARN\".${Color.ANSI_RESET}",
            bodyOf(lines[0])
        )
        assertTrue(bodyOf(lines[1]).startsWith("${Color.ANSI_BLUE}INFO --> Session ID: "))
    }

    @Test
    fun consoleLogLevelSetsLoggerLevel() {
        try {
            val output = loadConfig("debug")

            assertEquals(LogLevel.DEBUG.value, MainConfig.consoleLogLevel)
            assertEquals(LogLevel.DEBUG, Logger.level)
            val lines = output.lines().filter { it.isNotEmpty() }
            assertEquals(1, lines.size)
            assertTrue(bodyOf(lines[0]).startsWith("${Color.ANSI_BLUE}INFO --> Session ID: "))
        } finally {
            loadConfig("INFO")
        }
    }

    /**
     * Loads the configuration with the given console log level and returns the printed output.
     */
    private fun loadConfig(consoleLogLevel: String): String {
        val (_, output) = captureOutput { MainConfig.load(configuration(consoleLogLevel)) }
        return output
    }

    private fun normalizedOutput(): String {
        val (_, output) = captureOutput {
            Logger.info("info text", "Probe")
            TestLogger.log("01", "TEST_01", "Step", ActionResult(ActionStatus.PASSED))
        }
        val lines = output.lines().filter { it.isNotEmpty() }
        assertEquals(2, lines.size)
        assertTrue(lines.all { LINE_PATTERN.matches(it) }, "Every line must start with Latin digits: $output")
        return output.replace(ANY_PREFIX_PATTERN, "<prefix> ")
    }

    /**
     * Runs [block] with the standard output captured, so the lines of the logger can be checked.
     */
    private fun <T> captureOutput(block: () -> T): Pair<T, String> {
        val originalOut = System.out
        val captured = ByteArrayOutputStream()
        System.setOut(PrintStream(captured, true))
        try {
            return Pair(block(), captured.toString())
        } finally {
            System.setOut(originalOut)
        }
    }

    /**
     * Returns the part of a log line after the time and the identifier of the thread, so it can be
     * compared with an exact expected string.
     */
    private fun bodyOf(line: String): String {
        val match = PREFIX_PATTERN.find(line)
        assertTrue(match != null, "The line must start with the time and the thread identifier: $line")
        return line.substring(match.range.last + 1)
    }

    private fun configuration(consoleLogLevel: String): JSONObject {
        val main = JSONObject()
            .put("name", "LoggerTest")
            .put("threads", 1)
            .put("driverImpl", "driver.Driver")
            .put("reporterImpl", "reporter.ConsoleReporter")
            .put("testSource", "tests")
            .put("consoleLogLevel", consoleLogLevel)
        return JSONObject().put("Main", main)
    }

    private companion object {
        const val TIME_PATTERN = "yyyy-MM-dd HH:mm:ss.SSS"
        val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern(TIME_PATTERN, Locale.ROOT)
        val PREFIX_PATTERN = Regex("^\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d{3} \\[#\\d+] ")
        val ANY_PREFIX_PATTERN = Regex("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d{3} \\[#\\d+] ")
        val LINE_PATTERN = Regex("^\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d{3} \\[#\\d+] .*$")
    }
}
