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
import java.util.regex.Matcher
import java.util.regex.Pattern

class GetUrlValueAction(private val alias: String) : BaseAction() {
    private var url: String? = null
    private var value: String? = null
    @SuppressWarnings("WeakerAccess")
    var pattern: String? = null

    override fun getName(): String {
        return Localization.get("GetUrlValueAction.DefaultName")
    }

    override fun perform(): ActionResult {
        url = DriverSession.getSession().getCurrentUrl()
        value =
            if (pattern != null) {
                val pattern: Pattern = Pattern.compile(pattern!!)
                val matcher: Matcher = pattern.matcher(url!!)
                if (matcher.find()) {
                    if (matcher.groupCount()>0)
                        matcher.group(1)
                    else
                        url!!.substring(matcher.start(), matcher.end())
                } else {
                    return broke(Localization.get("GetUrlValueAction.NoMatchFound", pattern))
                }
            } else {
                url
            }
        ValueStorage.setValue(alias, value!!)
        return pass()
    }

    override fun getParameters(): Map<String, Any> {
        return parameters {
            "url" to url
            "alias" to alias
            "pattern" to pattern
            if (value != url)
                "value" to value
        }
    }
}

/**
 * Gets the current URL and saves as [alias]
 *
 * @param alias the name of the variable of the test storage to save the URL in
 * @param function the block that configures the action before it runs
 */
fun getUrlValue(alias: String, function: (GetUrlValueAction.() -> Unit)? = null): ActionData {
    return runAction(GetUrlValueAction(alias), function)
}
