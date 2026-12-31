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

package action.actions.web

import action.ActionData
import action.ActionResult
import action.BaseAction
import action.parameters
import action.runAction
import config.Localization
import driver.DriverSession
import storage.ValueStorage
import utils.ResourceUtils


class ExecuteJavaScriptAction : BaseAction() {
    var script: String? = null
    var jsFile: String? = null
    private var jsFileParameters: HashMap<String, String> = HashMap()

    override fun getName(): String {
        return Localization.get("ExecuteJavaScriptAction.DefaultName")
    }

    override fun perform(): ActionResult {
        if (script == null && jsFile != null) script = ResourceUtils().getResourceByName("js/$jsFile")
        if (script.isNullOrEmpty()) return broke(Localization.get("ExecuteJavaScriptAction.ScriptIsEmpty"))

        if (!jsFile.isNullOrEmpty()) {
            jsFileParameters.forEach {
                script = script!!.replace("{${it.key}}", it.value)
            }
        } else {
            script = ValueStorage.replace(script!!)
        }

        DriverSession.getSession().executeJavaScript(script!!)
        return pass()
    }

    override fun getParameters(): Map<String, Any> {
        val fileParameters = jsFileParameters.entries.associate { it.key to it.value }
        return parameters {
            "script" to script
        } + fileParameters
    }

    /**
     * Specifies the parameter to replace in the js file
     */
    fun jsFileParameter(param: String, value: String) {
        jsFileParameters[param] = ValueStorage.replace(value)
    }
}

/**
 * Executes JavaScript
 *
 * The script is taken from [ExecuteJavaScriptAction.script] or from the file of the `js` directory
 * of the resources; the parameters of the file replace the `{param}` placeholders of the script.
 *
 * @param function the block that configures the action before it runs
 */
fun executeJavaScript(function: (ExecuteJavaScriptAction.() -> Unit)? = null): ActionData {
    return runAction(ExecuteJavaScriptAction(), function)
}
