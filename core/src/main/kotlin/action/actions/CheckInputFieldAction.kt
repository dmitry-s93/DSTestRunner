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

package action.actions

import action.ActionData
import action.ActionResult
import action.ElementAction
import action.helper.ActionHelper
import action.parameters
import action.runAction
import com.github.curiousoddman.rgxgen.RgxGen
import config.Localization
import driver.DriverSession
import test.element.Locator
import test.page.Element


class CheckInputFieldAction(element: Element) : ElementAction(element) {
    private var doNotCheckAllowedChars: Boolean = false

    var maxSize: Int? = null
    var pattern: String? = null
    var allowedChars: String? = null

    override fun getName(): String {
        return Localization.get("CheckFieldAction.DefaultName", element.displayName)
    }

    override fun getErrorKey(): String {
        return "CheckFieldAction.GeneralError"
    }

    override fun perform(): ActionResult {
        val locator = resolveLocator() ?: return brokeEmptyLocator()

        if (maxSize == null) maxSize = element.maxSize
        if (pattern == null) pattern = element.pattern
        if (allowedChars.isNullOrEmpty()) allowedChars = element.allowedChars
        if (allowedChars.isNullOrEmpty())
            allowedChars = "."
        else
            allowedChars = "[$allowedChars]"

        val result = checkFieldSize(locator) + checkAllowedChars(locator) +
            checkNotAllowedChars(locator) + checkPattern(locator)
        if (result.isNotEmpty()) {
            return fail(result.substring(0, result.length - 1))
        }
        return pass()
    }

    private fun checkFieldSize(locator: Locator): String {
        if (maxSize == null)
            return ""
        val genCharsCount = maxSize!! * 2
        val generatedString = RgxGen.parse("$allowedChars{$genCharsCount}").generate()
        DriverSession.getSession().setValue(locator, generatedString)
        val value = DriverSession.getSession().getElementValue(locator)
        if (value.length != maxSize) {
            val currentSize = if (value.length == genCharsCount) "≥${value.length}" else value.length
            return Localization.get("CheckFieldAction.ValueLengthIsNotAsExpected", currentSize, maxSize) + "\n"
        }
        return ""
    }

    private fun checkAllowedChars(locator: Locator): String {
        if (doNotCheckAllowedChars)
            return ""
        val generatedString = removeDuplicateChars(RgxGen.parse("$allowedChars{256}").generate())
        DriverSession.getSession().setValue(locator, generatedString)
        val value = DriverSession.getSession().getElementValue(locator)
        var valueLength = value.length
        if (generatedString.length < valueLength)
            valueLength = generatedString.length
        if (value != generatedString.substring(0, valueLength)) {
            var notEnteredChars = ""
            generatedString.forEach { char ->
                if (!value.contains(char))
                    notEnteredChars += char
            }
            if (notEnteredChars.isNotEmpty())
                return Localization.get("CheckFieldAction.NotPossibleToEnterAllowedCharacters", notEnteredChars) + "\n"
        }
        return ""
    }

    private fun checkNotAllowedChars(locator: Locator): String {
        if (allowedChars == ".")
            return ""
        val generatedString = removeDuplicateChars(RgxGen.parse("$allowedChars{256}").generateNotMatching())
        DriverSession.getSession().setValue(locator, generatedString)
        val value = DriverSession.getSession().getElementValue(locator)
        if (value.isNotEmpty())
            return Localization.get("CheckFieldAction.PossibleToEnterUnallowedCharacters", value) + "\n"
        return ""
    }

    private fun checkPattern(locator: Locator): String {
        if (pattern == null)
            return ""
        val generatedString = RgxGen.parse(pattern).generate()
        DriverSession.getSession().setValue(locator, generatedString)
        val value = DriverSession.getSession().getElementValue(locator)
        if (value != generatedString)
            return Localization.get("CheckFieldAction.ValueDoesNotMatchExpected", value, generatedString) + "\n"
        return ""
    }

    private fun removeDuplicateChars(string: String): String {
        val charSet: MutableSet<Char> = LinkedHashSet()
        for (char in string.toCharArray()) {
            charSet.add(char)
        }
        val stringBuilder = StringBuilder()
        for (char in charSet) {
            stringBuilder.append(char)
        }
        return stringBuilder.toString()
    }

    override fun getParameters(): Map<String, Any> {
        return super.getParameters() + parameters {
            "maxSize" to maxSize
            "pattern" to pattern
            if (allowedChars != ".")
                "allowedCharsPattern" to allowedChars
            if (doNotCheckAllowedChars)
                "doNotCheckAllowedChars" to true
        }
    }

    fun doNotCheckAllowedChars() {
        doNotCheckAllowedChars = true
    }
}

/**
 * Checks the value of the input field [element] against certain parameters.
 *
 * The action enters the generated values into the field and compares what the field keeps with the
 * limits of the element and of the action: the maximum length, the characters that are allowed, the
 * characters that are not allowed and the pattern of the value.
 *
 * @param element the input field to check
 * @param function the block that configures the action before it runs
 */
fun checkInputField(element: Element, function: (CheckInputFieldAction.() -> Unit)? = null): ActionData {
    return runAction(CheckInputFieldAction(element), function)
}

/**
 * Checks the value of the input field of the current page that is named [elementName] against
 * certain parameters.
 *
 * The element is taken from the current page, so the step is broken when the page or the element
 * is not set.
 *
 * @param elementName the name of the input field on the current page
 * @param function the block that configures the action before it runs
 */
@Deprecated("Use an Element class object instead of a string")
fun checkInputField(elementName: String, function: (CheckInputFieldAction.() -> Unit)? = null): ActionData {
    val (element, result) = ActionHelper().getElement(elementName)
    if (element != null)
        return checkInputField(element, function)
    val name = Localization.get("CheckFieldAction.DefaultName", elementName)
    val time = System.currentTimeMillis()
    return ActionData(result!!, HashMap(), name, time, time)
}
