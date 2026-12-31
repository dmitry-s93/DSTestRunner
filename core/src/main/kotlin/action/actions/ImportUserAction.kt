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
import action.BaseAction
import action.parameters
import action.runAction
import config.Localization
import config.UserListConfig
import storage.ValueStorage

class ImportUserAction(private val name: String, private val prefix: String) : BaseAction() {
    private val parameters: HashMap<String, String> = HashMap()

    override fun getName(): String {
        return Localization.get("ImportUserAction.DefaultName", name)
    }

    override fun getErrorKey(): String {
        return "ImportUserAction.GeneralError"
    }

    override fun perform(): ActionResult {
        if (name.isEmpty())
            return broke(Localization.get("ImportUserAction.NameCanNotBeEmpty"))
        val userData = UserListConfig.getUser(name)
            ?: return broke(Localization.get("ImportUserAction.UserNotFoundInConfig", name))
        userData.forEach { (fieldName, fieldValue) ->
            ValueStorage.setValue("${prefix}_${fieldName}", fieldValue)
            parameters["${prefix}_${fieldName}"] = fieldValue
        }
        return pass()
    }

    override fun getParameters(): Map<String, Any> {
        parameters["user"] = name
        return parameters
    }
}

/**
 * Imports the values of the user [name] from the configuration into the test storage.
 *
 * Every field of the user is saved under the name of the field with the prefix [prefix], so the
 * fields of the user are available in the test storage and in the parameters of the step.
 *
 * @param name the name of the user in the configuration
 * @param prefix the prefix of the names of the variables of the test storage
 * @param function the block that configures the action before it runs
 */
fun importUser(name: String, prefix: String, function: (ImportUserAction.() -> Unit)? = null): ActionData {
    return runAction(ImportUserAction(name, prefix), function)
}
