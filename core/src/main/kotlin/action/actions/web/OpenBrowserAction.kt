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
import config.WebDriverConfig
import driver.DriverSession
import driver.web.BrowserType
import driver.web.CurrentBrowser
import storage.PageStorage
import test.page.Page
import test.page.PageData

class OpenBrowserAction(private val page: Page, private val browserType: BrowserType) : BaseAction() {
    private val pageUrl: String = page.pageData.getUrl()
    private val pageName: String = page.pageData.pageName

    override fun getName(): String {
        return Localization.get("OpenBrowserAction.DefaultName", pageName)
    }

    override fun perform(): ActionResult {
        PageStorage.setCurrentPage(page.pageData)
        if (pageUrl.isEmpty())
            return broke(Localization.get("General.PageUrlNotSpecified"))
        CurrentBrowser.setBrowserType(browserType)
        DriverSession.createSession()
        DriverSession.getSession().setPage(pageUrl)
        return pass()
    }

    override fun getParameters(): Map<String, Any> {
        return parameters {
            "pageName" to pageName
            "pageUrl" to pageUrl
        }
    }
}

/**
 * Opens the browser and loads the page [page].
 *
 * @param page the page to open
 * @param browserType the browser to start; the browser of the configuration is used when it is not set
 * @param function the block that configures the action before it runs
 */
fun openBrowser(page: Page, browserType: BrowserType = WebDriverConfig.browserType, function: (OpenBrowserAction.() -> Unit)? = null): ActionData {
    return runAction(OpenBrowserAction(page, browserType), function)
}

/**
 * Opens the browser and loads the page with the data [page].
 *
 * @param page the data of the page to open
 * @param browserType the browser to start; the browser of the configuration is used when it is not set
 * @param function the block that configures the action before it runs
 */
@Deprecated("Use Page class object instead of PageData")
fun openBrowser(page: PageData, browserType: BrowserType = WebDriverConfig.browserType, function: (OpenBrowserAction.() -> Unit)? = null): ActionData {
    return openBrowser(Page(page), browserType, function)
}
