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

package test

import action.ActionData
import action.ActionResult
import action.ActionStatus
import action.ImageComparisonData
import config.ComparisonSettingsProvider
import config.Localization
import logger.TestLogger
import reporter.ReportEmitter
import reporter.TestMetadata
import test.error.TestFailedError
import utils.ImageComparisonSettings
import utils.ScreenshotVerifier
import utils.toStepParameters
import utils.StepScreenshotData

/**
 * The base class of a test: describes the scenario of the test with steps and blocks.
 *
 * The lifecycle of a test is two phases. The object is created with the no-argument constructor and
 * does nothing by itself: the metadata of the test comes from the annotations of its class, and the
 * scenario is written in [execute]. The test is started by [run], which the worker of the run calls
 * once the session of the receivers of the reports is created.
 *
 * [run] does the following, in this order:
 *
 * 1. resets the state of the instance, so the same object can run again: the stack of the contexts
 *    and the accumulated statuses of the previous attempt are dropped;
 * 2. reads the metadata of the test: the annotations [TestCase], [TestSuite] and [TestTags] of the
 *    class of the test, or the metadata the internal seam of the test stand of the framework gives;
 *    a test that has neither fails with [IllegalStateException];
 * 3. sends the identity of the test to the receivers of the reports: `setTestInfo` and
 *    `setTestMetadata` of [ReportEmitter];
 * 4. calls [execute] and handles the errors of the steps of the test: a failed required step of the
 *    top level stops the rest of the scenario and does not leave the test, an error of the code of
 *    the test outside a step leaves [run] to its caller.
 *
 * One attempt is one session of the receivers: the session is created and closed by the worker of
 * the run ([ReporterSession]), and a receiver that records the test when it gets the identity of the
 * test (`setTestInfo`) must not get a second identity in the same session. A retry is a second call
 * of [run] on the same object in a new session, not a new object built by reflection.
 *
 * The steps are allowed only while [run] is executing [execute]: a call of `step`, `before` or
 * `after` before the start of [run] and after its end fails with [IllegalStateException] that names
 * [execute]. The check covers the helpers of the tests too, because a helper comes to the same
 * methods.
 *
 * The state of the steps is kept in a stack of contexts, one context per level of nesting: the
 * context of the test itself is at the bottom, the context of a composite step is pushed while the
 * body of that step runs and popped when the step is closed. A step works with the context of its
 * own level only, so it neither overwrites the state of the parent step nor leaks its own state to
 * a neighbour step.
 *
 * A composite step aggregates the statuses of the steps of its level and the status of its own
 * failure, an atomic step takes the status of its action. The failure of a required step stops the
 * block that owns the step; the block `after` runs in any case, including the failure of `before`
 * or of the main scenario of the same level.
 *
 * The errors thrown by the code of a test inside a step or a block of a composite step are reported
 * as a broken step and the step is closed in `finally`. The errors of the virtual machine, of the
 * linkage of classes, of the death of a thread and of a driver method that is not implemented are
 * not caught and abort the test. The code of a test that runs outside the steps, including the code
 * of the blocks of the test itself, is not guarded either.
 */
abstract class TestBuilder() : StepScope, HookScope {
    /**
     * The metadata of the test that the test stand of the framework passes instead of the
     * annotations: the seam is internal to the module, so the tests of the modules of the tests
     * declare their metadata with the annotations only.
     */
    private var seamMetadata: TestMetadata? = null

    /** The identifier of the test, taken from the metadata when [run] starts. */
    private var testId: String = ""

    /** True while [run] is executing [execute]: only then the steps are allowed. */
    private var scenarioRunning: Boolean = false

    /** The contexts of the levels of nesting; the context of the test is the first one. */
    private val stepContexts: ArrayDeque<StepContext> = ArrayDeque()

    /**
     * Creates a test whose metadata is given by the test stand of the framework instead of the
     * annotations of the class of the test.
     */
    internal constructor(metadata: TestMetadata) : this() {
        seamMetadata = metadata
    }

    /**
     * The scenario of the test: the steps, the blocks and the hooks of the test are written here.
     *
     * The method is called by [run] once the metadata of the test is sent to the receivers of the
     * reports. The steps of the scenario are allowed only inside it.
     */
    abstract fun execute()

    /**
     * Runs the test: resets the state, reads the metadata, sends it to the receivers of the reports
     * and calls [execute].
     *
     * The state of the instance is reset at the start of every call, so the same object runs again
     * with the same result: the retry of a test is a second call of [run] in a new session of the
     * receivers of the reports.
     *
     * Throws [IllegalStateException] when the class of the test has neither [TestCase] nor the
     * metadata of the internal seam: the test has no identity to report.
     */
    fun run() {
        resetState()
        val metadata = resolveMetadata()
        testId = metadata.id
        pushContext(StepContext(path = testId))
        ReportEmitter.setTestInfo(metadata.id, metadata.name)
        ReportEmitter.setTestMetadata(metadata)
        scenarioRunning = true
        try {
            execute()
        } finally {
            scenarioRunning = false
        }
    }

    /** Drops the state of the previous attempt of the test, so [run] can be called again. */
    private fun resetState() {
        stepContexts.clear()
        testId = ""
        scenarioRunning = false
    }

    /**
     * Returns the metadata of the test: the metadata of the internal seam when the test stand of
     * the framework gave it, otherwise the annotations of the class of the test.
     */
    private fun resolveMetadata(): TestMetadata {
        seamMetadata?.let { return it }
        return TestAnnotations.metadata(this::class)
            ?: throw IllegalStateException(
                "The test ${this::class.qualifiedName} has no metadata: " +
                    "annotate the class with @TestCase(id, name)"
            )
    }

    /**
     * Throws [IllegalStateException] when a step is called outside the phase of the execution of
     * the scenario: the steps belong to [execute] only.
     */
    private fun ensureScenarioRunning() {
        if (scenarioRunning)
            return
        throw IllegalStateException(
            "Steps are not allowed outside the execution of the test: " +
                "override fun execute() and call step/before/after there"
        )
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun before(function: HookScope.() -> Unit) {
        ensureScenarioRunning()
        runHook(StepHook.BEFORE) { function(this) }
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun after(function: HookScope.() -> Unit) {
        ensureScenarioRunning()
        runHook(StepHook.AFTER) { function(this) }
    }

    private fun runHook(hook: StepHook, function: () -> Unit) {
        val context = currentContext
        val previousHook = context.hook
        context.hook = hook
        try {
            executeSteps(function)
        } finally {
            context.hook = previousHook
        }
    }

    /**
     * Runs a block of the current level: the steps of the block are required, the failure of a
     * required step is handed to the block and stops the rest of the block.
     *
     * An error of the code of the block itself makes the level broken and skips the blocks that
     * follow, so a composite step with a broken `before` does not run its body; the block
     * `after` of the same level still runs. The code of the blocks of the test itself is the code
     * of the test outside a step, so its errors are thrown to the caller.
     */
    private fun executeSteps(function: () -> Unit) {
        val context = currentContext
        val thisRequired = context.required
        context.required = true
        context.blockDepth++
        try {
            function()
        } catch (e: TestFailedError) {
            context.failedBlock = true
        } catch (e: Throwable) {
            StepErrors.restoreInterrupt(e)
            if (context === rootContext || StepErrors.isCritical(e))
                throw e
            context.ownFailure = true
            context.failedBlock = true
            markBroken(context)
        } finally {
            context.blockDepth--
            context.required = thisRequired
        }
    }

    /**
     * Executes an atomic step.
     *
     * The name of the step is [name] when it is not empty, otherwise the name of the action that
     * the data carries. The value is taken as it is written: it is neither trimmed nor normalized.
     * The name is not kept anywhere after the step, so the next step takes its own name.
     */
    override fun step(id: String, actionData: ActionData, name: String, optional: Boolean) {
        ensureScenarioRunning()
        val context = currentContext
        if (isScenarioFinished(context))
            return
        var stepName = name
        if (stepName.isEmpty())
            stepName = actionData.actionName
        var stepResult = actionData.actionResult
        // The parameters of the action keep their types until the report, so the step converts them
        // to the strings of the event in one place.
        val stepParams = toStepParameters(actionData.actionParameters)
        val screenshot = actionData.screenshot
        val startTime = actionData.startTime
        var stopTime = actionData.stopTime
        // The name of the start event keeps the name of the action: the sign of the comparison is
        // added to the name of the step later, after the comparison of the screenshots.
        val startEventName = stepName
        val startReported = isReported(context.hook, stepResult.getStatus())
        if (startReported)
            ReportEmitter.stepStarted(id, context.path, startEventName, startTime, isContainer = false)
        var imageComparisonData: ImageComparisonData? = null
        // The step is required unless the caller made it optional: the comparison of the
        // screenshots does not stop the test either.
        var stepRequired = !optional
        try {
            if (startReported && screenshot != null && stepResult.getStatus() == ActionStatus.PASSED) {
                // The failure of the comparison of the screenshots does not stop the test, so the
                // step of the comparison is optional.
                stepRequired = false
                // The settings are taken at the moment of the step, so a change of the
                // configuration between the steps is seen by the next step.
                val comparisonSettings: ImageComparisonSettings = ComparisonSettingsProvider().settings()
                val (compareStepResult, compareScreenData) = ScreenshotVerifier(
                    StepScreenshotData(testId, context.path, id, screenshot),
                    comparisonSettings,
                    { key, args -> Localization.get(key, *args) }
                ).verify()
                stepName += " \uD83D\uDDBC"
                stepResult = compareStepResult
                imageComparisonData = compareScreenData
                stopTime = System.currentTimeMillis()
            }
        } finally {
            // The finish of the step is emitted in `finally`, so an error of the comparison of the
            // screenshots still leaves the step with its finish event.
            if (isReported(context.hook, stepResult.getStatus())) {
                ReportEmitter.stepFinished(
                    id,
                    context.path,
                    stepName,
                    stepParams,
                    stepResult,
                    imageComparisonData,
                    startTime,
                    stopTime
                )
            }
        }
        TestLogger.log(id, context.path, stepName, stepResult)
        if (stepResult.getStatus() > context.status)
            context.status = stepResult.getStatus()
        if (stepRequired && (stepResult.getStatus() == ActionStatus.FAILED || stepResult.getStatus() == ActionStatus.BROKEN))
            failRequiredStep(context)
    }

    override fun step(id: String, name: String, optional: Boolean, function: StepScope.() -> Unit) {
        ensureScenarioRunning()
        val parent = currentContext
        if (isScenarioFinished(parent))
            return
        val context = StepContext(path = "${parent.path}.$id", hook = parent.hook)
        // The optionality belongs to the step itself: the level of the step is its own, so the
        // optionality of the parent level is not touched.
        context.required = !optional
        pushContext(context)
        val startTime = System.currentTimeMillis()
        // The status of a composite step is known only when it is closed, so the start of a step of
        // a hook is emitted together with its finish: a passing step of a hook has neither.
        val startReported = parent.hook == null
        if (startReported)
            ReportEmitter.stepStarted(id, parent.path, name, startTime, isContainer = true)
        var criticalError: Throwable? = null
        try {
            function(this)
        } catch (e: TestFailedError) {
            context.failedBlock = true
        } catch (e: Throwable) {
            StepErrors.restoreInterrupt(e)
            if (StepErrors.isCritical(e))
                criticalError = e
            else {
                context.ownFailure = true
            }
        } finally {
            try {
                if (criticalError == null)
                    closeCompositeStep(parent, context, id, name, startTime, startReported)
            } finally {
                popContext()
            }
        }
        if (criticalError != null)
            throw criticalError
        if ((context.failedBlock || context.ownFailure) && context.required)
            failRequiredStep(parent)
    }

    /**
     * Closes a composite step: its status is the worst of the statuses of the steps of its level and
     * of its own failure; the step is written to the log and, unless it is a passing step of a hook,
     * to the report. The status of the step is aggregated into the parent level.
     */
    private fun closeCompositeStep(
        parent: StepContext,
        context: StepContext,
        id: String,
        name: String,
        startTime: Long,
        startReported: Boolean
    ) {
        val stopTime = System.currentTimeMillis()
        if (context.ownFailure)
            markBroken(context)
        val status = context.status
        TestLogger.log(id, parent.path, name, ActionResult(status))
        if (isReported(parent.hook, status)) {
            if (!startReported)
                ReportEmitter.stepStarted(id, parent.path, name, startTime, isContainer = true)
            ReportEmitter.stepFinished(
                id,
                parent.path,
                name,
                HashMap(),
                ActionResult(status),
                null,
                startTime,
                stopTime
            )
        }
        if (status > parent.status)
            parent.status = status
    }

    /**
     * Returns true when a step with the given status of the given hook is reported: the steps of the
     * test itself are always reported, the steps of `before` and `after` only when they failed.
     *
     * The start and the finish of a step are emitted by the same condition, so a passing step of a
     * hook has neither of the events.
     */
    private fun isReported(hook: StepHook?, status: ActionStatus): Boolean {
        return hook == null || status != ActionStatus.PASSED
    }

    /**
     * Stops the steps of the level that owns the failed step.
     *
     * A step that is called outside a block does not throw: the scenario of a test is written in
     * `execute` and the body of a composite step is written in the same way, so the error of such a
     * step is handled by the step itself and does not abort the test. The rest of the steps of the
     * level is not executed, the blocks `before` and `after` of the level still run.
     */
    private fun failRequiredStep(level: StepContext) {
        level.failedBlock = true
        if (level.blockDepth == 0)
            return
        throw TestFailedError()
    }

    /**
     * Returns true when the steps of the level are over: a required step of the level failed and
     * the code runs neither in `before` nor in `after` of that level.
     */
    private fun isScenarioFinished(context: StepContext): Boolean {
        return context.failedBlock && context.hook == null
    }

    private fun markBroken(context: StepContext) {
        if (context.status < ActionStatus.BROKEN)
            context.status = ActionStatus.BROKEN
    }

    private val currentContext: StepContext
        get() = stepContexts.last()

    private val rootContext: StepContext
        get() = stepContexts.first()

    private fun pushContext(context: StepContext) {
        stepContexts.addLast(context)
    }

    private fun popContext() {
        stepContexts.removeLast()
    }
}
