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
import action.ActionReturn
import action.ActionStatus
import action.ImageComparisonData
import config.ComparisonSettingsProvider
import config.Localization
import logger.Logger
import logger.TestLogger
import reporter.ReportEmitter
import reporter.allure.AllureReporter
import reporter.allure.allure as allureReport
import test.error.TestFailedError
import utils.ImageComparisonSettings
import utils.ScreenshotVerifier
import utils.toStepParameters
import utils.StepScreenshotData

/**
 * The base class of a test: describes the scenario of the test with steps and blocks.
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
open class TestBuilder(id: String, name: String) : StepScope, StepsScope, HookScope {
    private val testId: String
    private val testName: String

    /** The contexts of the levels of nesting; the context of the test is the first one. */
    private val stepContexts: ArrayDeque<StepContext> = ArrayDeque()

    /** The contexts of the levels whose deprecated `steps` block is running now. */
    private val stepsBlockContexts: ArrayDeque<StepContext> = ArrayDeque()

    /** The contexts of the levels whose hook block is running now. */
    private val hookContexts: ArrayDeque<StepContext> = ArrayDeque()

    /** The contexts of the levels that already started a step, the deprecated `optional()` is late. */
    private val startedStepContexts: MutableSet<StepContext> = HashSet()

    /**
     * Whether the block of the action of the atomic step that is being built made that step
     * optional: the block runs before the step itself, so the flag is consumed by the step.
     */
    private var actionOptional: Boolean = false

    /**
     * The name of the step as it is written in the block of an action.
     *
     * The property is the channel through which the assignment `name = "…"` of the block of an
     * action reaches the action itself: the value is kept in [ActionReturn.customName] of the
     * action, so the name belongs to the action and not to the test. An action that fails before
     * the data of the step is built carries its own name with it and does not hand it to the next
     * step. An empty value means that the step keeps the default name of the action.
     */
    var ActionReturn.name: String
        get() = customName
        set(value) {
            customName = value
        }

    init {
        testId = id
        testName = name
        pushContext(StepContext(path = testId))
        ReportEmitter.setTestInfo(testId, testName)
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun before(function: HookScope.() -> Unit) {
        runHook(StepHook.BEFORE) { function(this) }
    }

    @Deprecated(
        "The steps of a composite step are called in its body: the steps block is not needed",
        ReplaceWith("run function()")
    )
    override fun steps(function: StepsScope.() -> Unit) {
        val context = currentContext
        if (context.failedBlock)
            return
        stepsBlockContexts.addLast(context)
        try {
            executeSteps { function(this) }
        } finally {
            stepsBlockContexts.removeLast()
        }
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun after(function: HookScope.() -> Unit) {
        runHook(StepHook.AFTER) { function(this) }
    }

    /**
     * Sets the metadata of the report of the test.
     *
     * The declaration of the scope forbids the call inside a step or a hook; the override of the
     * test itself is the allowed place of the call.
     */
    @Suppress("OVERRIDE_DEPRECATION")
    override fun allure(function: AllureReporter.() -> Unit) {
        allureReport(function)
    }

    private fun runHook(hook: StepHook, function: () -> Unit) {
        val context = currentContext
        val previousHook = context.hook
        context.hook = hook
        hookContexts.addLast(context)
        try {
            executeSteps(function)
        } finally {
            hookContexts.removeLast()
            context.hook = previousHook
        }
    }

    /**
     * Runs a block of the current level: the steps of the block are required, the failure of a
     * required step is handed to the block and stops the rest of the block.
     *
     * An error of the code of the block itself makes the level broken and skips the blocks that
     * follow, so a composite step with a broken `before` does not run its `steps`; the block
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
        val context = currentContext
        // The block of the action runs before the step, so the flag it sets belongs to this step
        // only and is consumed here, even when the step is not executed.
        val optionalByAction = actionOptional
        actionOptional = false
        if (isScenarioFinished(context))
            return
        startedStepContexts.add(context)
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
        var stepRequired = !optional && !optionalByAction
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
        val parent = currentContext
        if (isScenarioFinished(parent))
            return
        startedStepContexts.add(parent)
        actionOptional = false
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
                startedStepContexts.remove(context)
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
     * `init` and the body of a composite step is written in the same way, so the error of such a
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

    /**
     * Makes the composite step whose body is running optional.
     *
     * The call is the deprecated `optional()` of the body of a composite step: it applies to the
     * step of the current level only when the call is made directly in the body of the step
     * before its nested steps. A call made outside the body of a step, in a block of the level or
     * after a nested step has been started is not applied and writes a warning to the log with the
     * path of the level.
     */
    @Deprecated(
        "Pass optional = true to step(...) instead of calling optional()",
        ReplaceWith("")
    )
    override fun optional() {
        val context = currentContext
        val inCompositeStep = context !== rootContext
        val inBlock = stepsBlockContexts.any { it === context } || hookContexts.any { it === context }
        if (!inCompositeStep || inBlock || startedStepContexts.contains(context)) {
            Logger.warning(
                "The call of optional() is ignored: the step is made optional by the parameter " +
                    "optional = true of step(...) or by optional() in the body of the step before " +
                    "its nested steps, path ${context.path}",
                "TestBuilder"
            )
            return
        }
        context.required = false
    }

    /**
     * Makes the atomic step that the action builds optional.
     *
     * The call is the deprecated `optional()` of the block of an action: the flag is kept until
     * the step of the action consumes it.
     */
    @Deprecated(
        "Pass optional = true to step(...) instead of calling optional()",
        ReplaceWith("")
    )
    fun ActionReturn.optional() {
        actionOptional = true
    }

    @Deprecated(
        "Steps are not allowed in the block of allure",
        level = DeprecationLevel.ERROR
    )
    fun AllureReporter.step(id: String, name: String, optional: Boolean = false, function: StepScope.() -> Unit) {
        throw UnsupportedOperationException("A step is not allowed in the block of allure")
    }

    @Deprecated(
        "Steps are not allowed in the block of allure",
        level = DeprecationLevel.ERROR
    )
    fun AllureReporter.step(id: String, actionData: ActionData, name: String = "", optional: Boolean = false) {
        throw UnsupportedOperationException("A step is not allowed in the block of allure")
    }
}
