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

package utils

import action.normalizeParameter
import org.json.JSONArray
import org.json.JSONObject

/**
 * Converts the parameters of a step to the strings that the report writes to the table of the
 * parameters of the step.
 *
 * The types of the parameters of an action are kept until the report, so the conversion is done at
 * the boundary of the report, in one place. A string is written as it is, a number and a boolean
 * are written by `toString`, an enumeration constant is written by its name, a collection is
 * written as a JSON array and a structure is written as a JSON object. A value that is null is not
 * written.
 */
fun toStepParameters(parameters: Map<String, Any>): Map<String, String> {
    val result = LinkedHashMap<String, String>()
    parameters.forEach { (key, value) ->
        val normalized = normalizeParameter(value) ?: return@forEach
        result[key] = toStepParameterValue(normalized)
    }
    return result
}

private fun toStepParameterValue(value: Any): String {
    return when (value) {
        is String -> value
        is Number, is Boolean -> value.toString()
        is Enum<*> -> value.name
        is Collection<*> -> JSONArray(value).toString()
        is Map<*, *> -> JSONObject(value).toString()
        else -> value.toString()
    }
}
