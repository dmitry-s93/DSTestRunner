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

import action.ActionData
import action.ActionResult
import action.ActionReturn
import action.ActionStatus
import config.MainConfig
import reporter.ReporterSession
import java.io.ByteArrayOutputStream
import java.io.PrintStream

/**
 * The configuration of a stand-in action.
 *
 * The stand-in derives from [ActionReturn], as the actions of the framework do, so the block of the
 * stand-in can set the name of the step with `name = "…"` and the name is kept by the action
 * itself. The lambda of the configuration of a framework action has the action as its receiver and
 * reaches the test through the outer receiver, so [TestBuilder.optional] can be called there. The
 * stand-in reproduces that shape: it declares no members of its own, so a call inside the lambda
 * goes to the test or to the action.
 */
internal class TestActionConfig : ActionReturn()

/**
 * Builds the data of an atomic step with the given status.
 *
 * [function] plays the role of the configuration lambda of an action: it is invoked before the data
 * is returned, so the test can call [TestBuilder.optional] there and can set the name of the step.
 * The name of the step is the name of the action when the block sets it, otherwise [name].
 */
internal fun testAction(
    status: ActionStatus,
    name: String = "Action $status",
    function: (TestActionConfig.() -> Unit)? = null
): ActionData {
    val action = TestActionConfig()
    function?.invoke(action)
    val stepName = action.customName.ifEmpty { name }
    val time = System.currentTimeMillis()
    return ActionData(ActionResult(status), HashMap(), stepName, time, time)
}

/** The data of a passing atomic step. */
internal fun passed(name: String = "Passing step"): ActionData = testAction(ActionStatus.PASSED, name)

/** The data of an atomic step with the given status. */
internal fun actionData(status: ActionStatus, name: String = "Action $status"): ActionData =
    testAction(status, name)

/**
 * A test whose scenario is given by [scenario] and runs in `init`, as the scenarios of the tests of
 * the framework do.
 */
internal fun testBuilder(id: String, scenario: TestBuilder.() -> Unit): TestBuilder =
    ScenarioTestBuilder(id, scenario)

private class ScenarioTestBuilder(id: String, scenario: TestBuilder.() -> Unit) : TestBuilder(id, "Test $id") {
    init {
        scenario()
    }
}

/**
 * Runs [block] with a reporter session that serves [RecordingReporter], and returns the statics to
 * their previous state afterwards: the list of the reporters of the configuration and the session of
 * the current thread.
 */
internal fun <T> withReporter(block: () -> T): T {
    return withReporterConfig {
        withReporterSession(block)
    }
}

/**
 * Runs [block] with a session created for the reporters that the configuration already holds, and
 * closes the session afterwards.
 */
internal fun <T> withReporterSession(block: () -> T): T {
    ReporterSession.createSession()
    try {
        return block()
    } finally {
        ReporterSession.closeSession()
        RecordingReporter.forgetClosed()
    }
}

/**
 * Runs [block] with [RecordingReporter] in the list of the reporters of the configuration, but
 * without a session: the code under test creates the session itself, as the worker of the run does.
 */
internal fun <T> withReporterConfig(block: () -> T): T {
    val reporters = MainConfig.reporterImpl
    val previous = reporters.toList()
    reporters.clear()
    reporters.add(RecordingReporter::class.java.name)
    try {
        return block()
    } finally {
        reporters.clear()
        reporters.addAll(previous)
        RecordingReporter.forgetClosed()
    }
}

/** Runs [block] with the standard output captured, so the lines of the step log can be checked. */
internal fun captureOutput(block: () -> Unit): String {
    val originalOut = System.out
    val captured = ByteArrayOutputStream()
    System.setOut(PrintStream(captured, true))
    try {
        block()
    } finally {
        System.setOut(originalOut)
    }
    return captured.toString()
}
