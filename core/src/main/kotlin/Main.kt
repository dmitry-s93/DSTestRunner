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

import config.ConfigLoader
import config.MainConfig
import logger.Logger
import storage.SessionParametersStorage
import test.DisabledTest
import test.TestCase
import test.TestAnnotations
import test.TestBuilder
import test.TestListFactory
import test.TestSuite
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.reflect.KClass


fun main(args: Array<String>) {
    println("Program arguments: ${args.joinToString()}")

    val argsHashMap = parseArguments(args)
    val configLoader = ConfigLoader()
    configLoader.loadConfiguration(getConfigurationFile(argsHashMap))

    val threadCount = getThreadCount(argsHashMap)
    val fullTestList = TestListFactory().getTestSource(MainConfig.testSource).getTestList()
    val testList = prepareSuite(fullTestList, argsHashMap)

    SessionParametersStorage.threadCount = threadCount

    configLoader.prepareReporters()

    executeTests(testList, threadCount)

    configLoader.finishReporters()
}

/**
 * A class of the list of the tests with the metadata of its annotations.
 *
 * The annotations are read before the class is instantiated: a class that the run does not start is
 * never created.
 */
internal class TestEntry(
    /** The class of the test. */
    val testClass: KClass<out TestBuilder>,
    /** The identity of the test, or null when the class has no [TestCase] annotation. */
    val testCase: TestCase?,
    /** The levels of the suite of the test, from the top section to the bottom one. */
    val suite: List<String>,
    /** The tags of the test as they are written, before the trimming and the duplicates are dropped. */
    val rawTags: List<String>,
    /** The tags of the test as the metadata of the test carries them. */
    val tags: List<String>,
    /** The reason why the test is switched off, or null when the test is not disabled. */
    val disabled: DisabledTest?
)

private fun parseArguments(args: Array<String>): HashMap<String, String> {
    val argsHashMap = HashMap<String, String>()
    args.forEach {
        val delimiterIndex = it.indexOf("=")
        argsHashMap[it.substring(0, delimiterIndex)] = it.substring(delimiterIndex + 1)
    }
    return argsHashMap
}

private fun getConfigurationFile(argsHashMap: HashMap<String, String>): String {
    val configurationFile = argsHashMap["-configuration"]
    if (configurationFile.isNullOrEmpty())
        return "configuration.json"
    return configurationFile
}

private fun getThreadCount(argsHashMap: HashMap<String, String>): Int {
    return argsHashMap["-threads"]?.toInt() ?: MainConfig.threads
}

private fun getSpecifiedTests(argsHashMap: HashMap<String, String>): List<String>? {
    return argsHashMap["-tests"]?.split(",")
}

/**
 * Prepares the tests of the run: reads the metadata of the whole list, validates it, applies the
 * arguments of the run and logs the summary of the suite.
 *
 * The order is fixed: the metadata of the whole list is validated first, so a class with a broken
 * metadata fails the run even when the arguments of the run leave it out; then the argument
 * `-tests` selects the classes by their simple names; then the metadata filters `-tags`, `-suite`
 * and `-id` select the classes; then the disabled tests are taken apart. The annotations are read
 * here, before the classes are created, so a class that is left out is never instantiated.
 *
 * The number of the tests to run is stored in [SessionParametersStorage], so the reports see the
 * tests that actually start.
 */
internal fun prepareSuite(
    fullTestList: List<KClass<out TestBuilder>>,
    argsHashMap: HashMap<String, String>
): List<KClass<out TestBuilder>> {
    val entries = readEntries(fullTestList)
    validateEntries(entries)
    val specified = selectBySimpleNames(entries, getSpecifiedTests(argsHashMap))
    val filtered = filterByMetadata(specified, argsHashMap)
    val disabled = filtered.filter { it.disabled != null }
    val toRun = filtered.filter { it.disabled == null }
    logSuiteSummary(toRun.size, specified.size, specified.size - filtered.size, disabled)
    SessionParametersStorage.testCount = toRun.size
    return toRun.map { it.testClass }
}

/** Reads the metadata of the annotations of every class of the list, without creating a test. */
internal fun readEntries(testList: List<KClass<out TestBuilder>>): List<TestEntry> {
    return testList.map { testClass ->
        TestEntry(
            testClass = testClass,
            testCase = TestAnnotations.testCase(testClass.java),
            suite = TestAnnotations.suiteLevels(testClass.java),
            rawTags = TestAnnotations.rawTags(testClass.java),
            tags = TestAnnotations.tags(testClass.java),
            disabled = TestAnnotations.disabled(testClass.java)
        )
    }
}

/**
 * Validates the metadata of the whole list of the tests and fails the run on the first violation.
 *
 * The checks are: every class has `@TestCase`; the identifier and the name of the test, the reason
 * of `@DisabledTest`, every level of `@TestSuite` and every value of `@TestTags` are not blank (the
 * tags are checked as they are written, before the trimming and the duplicates are dropped); the
 * identifiers of the tests are unique within the list; the suite of a test has at most
 * [TestSuite.MAX_LEVELS] levels.
 */
internal fun validateEntries(entries: List<TestEntry>) {
    val ids = HashMap<String, KClass<out TestBuilder>>()
    entries.forEach { entry ->
        val className = entry.testClass.qualifiedName ?: entry.testClass.simpleName
        val testCase = entry.testCase
            ?: throw IllegalStateException("The test $className has no @TestCase annotation")
        if (testCase.id.isBlank())
            throw IllegalStateException("The test $className has a blank identifier in @TestCase")
        if (testCase.name.isBlank())
            throw IllegalStateException("The test $className has a blank name in @TestCase")
        entry.disabled?.let { disabled ->
            if (disabled.reason.isBlank())
                throw IllegalStateException("The test $className has a blank reason in @DisabledTest")
        }
        if (entry.suite.size > TestSuite.MAX_LEVELS)
            throw IllegalStateException(
                "The test $className has ${entry.suite.size} levels in @TestSuite, " +
                    "the maximum is ${TestSuite.MAX_LEVELS}"
            )
        entry.suite.forEach { level ->
            if (level.isBlank())
                throw IllegalStateException("The test $className has a blank level in @TestSuite")
        }
        entry.rawTags.forEach { tag ->
            if (tag.isBlank())
                throw IllegalStateException("The test $className has a blank value in @TestTags")
        }
        val previous = ids.put(testCase.id, entry.testClass)
        if (previous != null)
            throw IllegalStateException(
                "The identifier '${testCase.id}' is used by ${previous.qualifiedName} " +
                    "and by $className"
            )
    }
}

/** Selects the classes whose simple name is named by the argument `-tests`. */
private fun selectBySimpleNames(entries: List<TestEntry>, specifiedTests: List<String>?): List<TestEntry> {
    if (specifiedTests == null)
        return entries
    val resTestList: MutableList<TestEntry> = ArrayList()
    specifiedTests.forEach { test ->
        entries.forEach { entry ->
            if (entry.testClass.simpleName == test)
                resTestList.add(entry)
        }
    }
    return resTestList
}

/**
 * Filters the classes by the metadata: `-tags`, `-suite` and `-id`.
 *
 * The values of one argument are joined by OR, the arguments are joined by AND. A tag matches
 * regardless of the case, the levels of a suite match exactly and the suite of a test matches when
 * its levels start with the levels of the argument. An empty result of the filters is not an error.
 */
private fun filterByMetadata(entries: List<TestEntry>, argsHashMap: HashMap<String, String>): List<TestEntry> {
    val tags = getFilterValues(argsHashMap, "-tags")
    val suites = getFilterValues(argsHashMap, "-suite")?.map { it.split("/") }
    val ids = getFilterValues(argsHashMap, "-id")
    return entries.filter { entry ->
        val testCase = entry.testCase!!
        val byTags = tags == null || entry.tags.any { tag -> tags.any { it.equals(tag, ignoreCase = true) } }
        val bySuite = suites == null || suites.any { levels -> entry.suite.startsWith(levels) }
        val byId = ids == null || ids.any { it == testCase.id }
        byTags && bySuite && byId
    }
}

private fun getFilterValues(argsHashMap: HashMap<String, String>, name: String): List<String>? {
    return argsHashMap[name]?.split(",")
}

/** Returns true when the levels of the suite of a test start with [prefix]. */
private fun List<String>.startsWith(prefix: List<String>): Boolean {
    if (size < prefix.size)
        return false
    return prefix.indices.all { this[it] == prefix[it] }
}

/**
 * Writes the summary of the suite to the log: how many tests run, how many the filters and the
 * disabled annotation left out, and the list of the disabled tests with their reasons.
 */
internal fun logSuiteSummary(
    toRun: Int,
    total: Int,
    filteredOut: Int,
    disabled: List<TestEntry>
) {
    Logger.info(
        "Tests to run: $toRun (total: $total, filtered out: $filteredOut, disabled: ${disabled.size})"
    )
    if (disabled.isEmpty())
        return
    Logger.info("Disabled tests (${disabled.size}):")
    disabled.forEach { entry ->
        Logger.info("- ${entry.testCase!!.id}: ${entry.disabled!!.reason}")
    }
}

private fun executeTests(testList: List<KClass<out TestBuilder>>, threads: Int) {
    val executor = Executors.newFixedThreadPool(threads)
    testList.forEach {
        val worker: Runnable = WorkerThread(it.qualifiedName!!)
        executor.execute(worker)
    }
    executor.shutdown()
    try {
        executor.awaitTermination(Long.MAX_VALUE, TimeUnit.NANOSECONDS)
    } catch (e: InterruptedException) {
        Thread.currentThread().interrupt()
    }
    Logger.info("Finished all threads")
}
