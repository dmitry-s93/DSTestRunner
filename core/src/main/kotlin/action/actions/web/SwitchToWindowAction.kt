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
import test.page.PageData

class SwitchToWindowAction(private val page: Page?) : BaseAction() {
    private val pageUrl: String? = page?.pageData?.getUrl()
    private val pageName: String? = page?.pageData?.pageName

    override fun getName(): String {
        if (page == null)
            return Localization.get("SwitchToWindowAction.DefaultName")
        return Localization.get("SwitchToWindowAction.DefaultNameWithPage", pageName)
    }

    override fun perform(): ActionResult {
        if (!DriverSession.getSession().switchToWindow(pageUrl))
            return fail(Localization.get("SwitchToWindowAction.UnableToFindWindow"))
        return pass()
    }

    override fun getParameters(): Map<String, Any> {
        return parameters {
            "pageName" to pageName
            "pageUrl" to pageUrl?.takeIf { it.isNotEmpty() }
        }
    }
}

/**
 * Switches to the window with [page]
 *
 * Switches to the first other window (if [page] is not specified)
 *
 * @param page the page whose window is activated; the first other window is activated when it is not set
 * @param function the block that configures the action before it runs
 */
fun switchToWindow(page: Page?, function: (SwitchToWindowAction.() -> Unit)? = null): ActionData {
    return runAction(SwitchToWindowAction(page), function)
}

/**
 * Switches to the window with [pageData]
 *
 * Switches to the first other window (if [pageData] is not specified)
 *
 * @param pageData the data of the page whose window is activated; the first other window is activated when it is not set
 * @param function the block that configures the action before it runs
 */
@Deprecated("Use Page class object instead of PageData")
fun switchToWindow(pageData: PageData?, function: (SwitchToWindowAction.() -> Unit)? = null): ActionData {
    var page: Page? = null
    if (pageData != null)
        page = Page(pageData)
    return switchToWindow(page, function)
}
