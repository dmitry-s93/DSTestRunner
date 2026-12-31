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

import test.element.Locator
import test.page.Element
import java.awt.Rectangle

/**
 * Builds the parameters of the step of an action.
 *
 * The values keep their own types: a string stays a string, a number stays a number, a boolean
 * stays a boolean, a collection stays a collection. A value that is null and an empty collection
 * are not added, so the parameters of the step never carry the text `null` or an empty list.
 *
 * The objects of the framework are normalized to simple values: an element becomes its display
 * name, a locator becomes its value, a rectangle becomes a structure with the fields `x`, `y`,
 * `width` and `height`, and an enumeration constant becomes its name. The elements of a collection
 * are normalized in the same way.
 *
 * ```
 * override fun getParameters(): Map<String, Any> = parameters {
 *     "elementName" to element
 *     "elementLocator" to elementLocator
 *     "waitAtMostMillis" to waitAtMostMillis
 * }
 * ```
 */
fun parameters(function: ParametersBuilder.() -> Unit): Map<String, Any> {
    val builder = ParametersBuilder()
    builder.function()
    return builder.build()
}

/**
 * The builder of the parameters of the step that is filled by [parameters].
 */
class ParametersBuilder {
    private val values: LinkedHashMap<String, Any> = LinkedHashMap()

    /**
     * Adds [value] under the key of the builder.
     *
     * A null value and an empty collection are not added.
     */
    infix fun String.to(value: Any?) {
        val normalized = normalizeParameter(value) ?: return
        if (normalized is Collection<*> && normalized.isEmpty())
            return
        if (normalized is Map<*, *> && normalized.isEmpty())
            return
        values[this] = normalized
    }

    /**
     * Returns the parameters that are added to the builder.
     */
    fun build(): Map<String, Any> {
        return values
    }
}

/**
 * Normalizes the value of a parameter to a simple value.
 *
 * An element becomes its display name, a locator becomes its value, a rectangle becomes a
 * structure with the fields `x`, `y`, `width` and `height`, an enumeration constant becomes its
 * name. A collection and a structure are normalized element by element; a null element of a
 * collection is dropped. Any other value, including null, is returned as it is.
 */
fun normalizeParameter(value: Any?): Any? {
    return when (value) {
        null -> null
        is Element -> value.displayName
        is Locator -> value.value
        is Rectangle -> linkedMapOf(
            "x" to value.x,
            "y" to value.y,
            "width" to value.width,
            "height" to value.height
        )
        is Enum<*> -> value.name
        is Collection<*> -> value.mapNotNull { normalizeParameter(it) }
        is Map<*, *> -> value.entries
            .mapNotNull { entry -> normalizeParameter(entry.value)?.let { entry.key.toString() to it } }
            .toMap(LinkedHashMap())
        else -> value
    }
}
