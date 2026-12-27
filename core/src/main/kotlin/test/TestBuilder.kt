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
import config.Localization
import config.MainConfig
import config.ScreenshotConfig
import logger.TestLogger
import reporter.ReporterHelper
import test.error.TestFailedError
import utils.ImageComparison
import utils.ImageComparisonSettings
import utils.ScreenshotStorage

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
open class TestBuilder(id: String, name: String) {
    private val testId: String
    private val testName: String

    /** The contexts of the levels of nesting; the context of the test is the first one. */
    private val stepContexts: ArrayDeque<StepContext> = ArrayDeque()

    var name: String = ""

    init {
        testId = id
        testName = name
        pushContext(StepContext(path = testId))
        ReporterHelper.setTestInfo(testId, testName)
    }

    fun before(function: () -> Unit) {
        runHook(StepHook.BEFORE, function)
    }

    fun steps(function: () -> Unit) {
        val context = currentContext
        if (context.failedBlock)
            return
        executeSteps(function)
    }

    fun after(function: () -> Unit) {
        runHook(StepHook.AFTER, function)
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

    fun step(id: String, actionData: ActionData) {
        val context = currentContext
        if (isScenarioFinished(context)) {
            name = ""
            return
        }
        var stepName = name
        if (stepName.isEmpty())
            stepName = actionData.actionName
        var stepResult = actionData.actionResult
        val stepParams = actionData.actionParameters
        val screenshot = actionData.screenshot
        val startTime = actionData.startTime
        var stopTime = actionData.stopTime
        if (context.hook == null || stepResult.getStatus() != ActionStatus.PASSED) {
            var imageComparisonData: ImageComparisonData? = null
            if (screenshot != null && stepResult.getStatus() == ActionStatus.PASSED) {
                // The failure of the comparison of the screenshots does not stop the test, so the
                // step of the comparison is optional.
                context.required = false
                val comparisonSettings = ImageComparisonSettings(
                    actualScreenshotDir = ScreenshotConfig.actualScreenshotDir,
                    baselineScreenshotDir = ScreenshotConfig.baselineScreenshotDir,
                    saveBaselineIfMissing = ScreenshotConfig.saveBaselineIfMissing,
                    expandIgnoredAreasByPixels = ScreenshotConfig.expandIgnoredAreasByPixels,
                    allowableDifference = ScreenshotConfig.allowableDifference,
                    sessionId = MainConfig.sessionId
                )
                val (compareStepResult, compareScreenData) = ImageComparison(
                    ScreenshotStorage(comparisonSettings, testId, context.path, id),
                    comparisonSettings,
                    { key, args -> Localization.get(key, *args) },
                    screenshot
                ).compare()
                stepName += " \uD83D\uDDBC"
                stepResult = compareStepResult
                imageComparisonData = compareScreenData
                stopTime = System.currentTimeMillis()
            }
            ReporterHelper.addStep(id, context.path, stepName, stepParams, stepResult, imageComparisonData, startTime, stopTime)
        }
        TestLogger.log(id, context.path, stepName, stepResult)
        name = ""
        if (stepResult.getStatus() > context.status)
            context.status = stepResult.getStatus()
        val stepRequired = context.required
        context.required = true
        if (stepRequired && (stepResult.getStatus() == ActionStatus.FAILED || stepResult.getStatus() == ActionStatus.BROKEN))
            failRequiredStep(context)
    }

    fun step(id: String, name: String, function: () -> Unit) {
        val parent = currentContext
        if (isScenarioFinished(parent))
            return
        val context = StepContext(path = "${parent.path}.$id", hook = parent.hook)
        // The flag of the level belongs to the step executed at that level: the composite step has
        // its own level and marks itself optional from its body.
        parent.required = true
        pushContext(context)
        val startTime = System.currentTimeMillis()
        var criticalError: Throwable? = null
        try {
            function()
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
                    closeCompositeStep(parent, context, id, name, startTime)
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
        startTime: Long
    ) {
        val stopTime = System.currentTimeMillis()
        if (context.ownFailure)
            markBroken(context)
        val status = context.status
        TestLogger.log(id, parent.path, name, ActionResult(status))
        if (parent.hook == null || status != ActionStatus.PASSED)
            ReporterHelper.addStep(id, parent.path, name, HashMap(), ActionResult(status), null, startTime, stopTime)
        if (status > parent.status)
            parent.status = status
    }

    /**
     * Stops the block that owns the failed step.
     *
     * A step of the root level that is called outside a block does not throw: the scenario of a
     * test is written in `init`, so the error of such a step is handled by the step itself and does
     * not abort the test. The rest of the scenario of the root level is not executed, the blocks
     * `before` and `after` still run.
     */
    private fun failRequiredStep(level: StepContext) {
        level.failedBlock = true
        if (level === rootContext && level.blockDepth == 0)
            return
        throw TestFailedError()
    }

    /**
     * Returns true when the scenario of the root level is over: a required step of the root level
     * failed and the code of the test runs neither in `before` nor in `after`.
     */
    private fun isScenarioFinished(context: StepContext): Boolean {
        return context === rootContext && context.failedBlock && context.hook == null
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
     * Makes the step optional.
     * The failure of an optional step does not prevent the test from continuing.
     */
    fun optional() {
        currentContext.required = false
    }
}
