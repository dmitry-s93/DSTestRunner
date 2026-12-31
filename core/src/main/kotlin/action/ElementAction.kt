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

package action

import config.Localization
import storage.ValueStorage
import test.element.Locator
import test.page.Element

/**
 * The base class of the actions that work with an element of the page.
 *
 * The class keeps the element, resolves its locator with the arguments of the locator and adds the
 * name and the locator of the element to the parameters of the step. An action of the element
 * resolves the locator in [perform] and leaves the step broken when the locator is empty.
 */
abstract class ElementAction(protected val element: Element) : BaseAction() {
    private var elementLocator: Locator = Locator(element.locator.value, element.locator.type)
    private val locatorArguments: ArrayList<String> = ArrayList()

    /**
     * Substitutes the argument into the element locator
     */
    fun locatorArgument(value: String) {
        locatorArguments.add(ValueStorage.replace(value))
    }

    /**
     * Substitutes the arguments of the locator into the locator of the element.
     *
     * Returns the resolved locator, or null when the locator of the element is empty: the step of
     * such an element is broken and the result is taken from [brokeEmptyLocator]. The resolved
     * locator is kept, so it is written to the parameters of the step.
     */
    protected fun resolveLocator(): Locator? {
        elementLocator = element.locator.withReplaceArgs(*locatorArguments.toTypedArray())
        if (elementLocator.value.isEmpty())
            return null
        return elementLocator
    }

    /**
     * Returns the broken result of a step whose element has an empty locator.
     */
    protected fun brokeEmptyLocator(): ActionResult {
        return broke(Localization.get(EMPTY_LOCATOR_KEY))
    }

    override fun getParameters(): Map<String, Any> {
        return parameters {
            "elementName" to element
            "elementLocator" to elementLocator
        }
    }

    companion object {
        /**
         * The key of the message about an element whose locator is not specified.
         */
        const val EMPTY_LOCATOR_KEY: String = "General.ElementLocatorNotSpecified"
    }
}
