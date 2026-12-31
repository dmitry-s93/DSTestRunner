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
import test.page.Page

class CloseWindowAction(private val page: Page?) : BaseAction() {
    private val pageUrl: String? = page?.pageData?.getUrl()

    override fun getName(): String {
        if (page == null)
            return Localization.get("CloseWindowAction.DefaultName")
        return Localization.get("CloseWindowAction.DefaultNameWithPage", page)
    }

    override fun perform(): ActionResult {
        if (!DriverSession.getSession().closeWindow(pageUrl))
            return fail(Localization.get("CloseWindowAction.UnableToFindWindow"))
        return pass()
    }

    override fun getParameters(): Map<String, Any> {
        return parameters {
            "pageName" to page?.pageData?.pageName
            "pageUrl" to pageUrl?.takeIf { it.isNotEmpty() }
        }
    }
}

/**
 * Closes the window with [page]
 *
 * Closes the active window (if [page] is not specified)
 *
 * @param page the page whose window is closed; the active window is closed when it is not set
 * @param function the block that configures the action before it runs
 */
fun closeWindow(page: Page? = null, function: (CloseWindowAction.() -> Unit)? = null): ActionData {
    return runAction(CloseWindowAction(page), function)
}
