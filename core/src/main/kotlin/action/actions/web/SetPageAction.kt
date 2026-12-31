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
import org.apache.hc.core5.http.NameValuePair
import org.apache.hc.core5.http.message.BasicNameValuePair
import org.apache.hc.core5.net.URIBuilder
import storage.PageStorage
import storage.ValueStorage
import test.page.Page
import test.page.PageData

class SetPageAction(private val page: Page) : BaseAction() {
    @SuppressWarnings("WeakerAccess")
    var pageUrl: String? = null
    private val pageName: String = page.pageData.pageName
    private val urlParameters: MutableList<NameValuePair> = mutableListOf()
    private val urlArguments: HashMap<String, String> = HashMap()

    override fun getName(): String {
        return Localization.get("SetPageAction.DefaultName", pageName)
    }

    override fun perform(): ActionResult {
        PageStorage.setCurrentPage(page.pageData)
        if (pageUrl == null)
            pageUrl = page.pageData.getUrl(urlArguments)
        if (pageUrl.isNullOrEmpty())
            return broke(Localization.get("General.PageUrlNotSpecified"))
        pageUrl = URIBuilder(pageUrl).addParameters(urlParameters).toString()
        DriverSession.getSession().setPage(pageUrl!!)
        return pass()
    }

    override fun getParameters(): Map<String, Any> {
        return parameters {
            "pageName" to pageName
            "pageUrl" to pageUrl
        }
    }

    /**
     * Adds a query parameter to the URL
     */
    fun addUrlParameter(param: String, value: String) {
        urlParameters.add(BasicNameValuePair(param, ValueStorage.replace(value)))
    }

    /**
     * Sets the value of the argument in the URL
     */
    fun setUrlArgument(arg: String, value: String) {
        urlArguments[arg] = ValueStorage.replace(value)
    }
}

/**
 * Goes to page [page]
 *
 * @param page the page to open
 * @param function the block that configures the action before it runs
 */
fun setPage(page: Page, function: (SetPageAction.() -> Unit)? = null): ActionData {
    return runAction(SetPageAction(page), function)
}

/**
 * Goes to page [page]
 *
 * @param page the data of the page to open
 * @param function the block that configures the action before it runs
 */
@Deprecated("Use Page class object instead of PageData")
fun setPage(page: PageData, function: (SetPageAction.() -> Unit)? = null): ActionData {
    return setPage(Page(page), function)
}
