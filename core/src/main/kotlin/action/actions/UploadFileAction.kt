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
import action.ElementAction
import action.helper.ActionHelper
import action.parameters
import action.runAction
import config.Localization
import driver.DriverSession
import storage.ValueStorage
import test.page.Element
import java.io.File

class UploadFileAction(element: Element, filePath: String) : ElementAction(element) {
    private val file: String = ValueStorage.replace(filePath)

    override fun getName(): String {
        return Localization.get("UploadFileAction.DefaultName", File(file).name, element.displayName)
    }

    override fun perform(): ActionResult {
        val locator = resolveLocator() ?: return brokeEmptyLocator()
        DriverSession.getSession().uploadFile(locator, file)
        return pass()
    }

    override fun getParameters(): Map<String, Any> {
        return super.getParameters() + parameters {
            "file" to file
        }
    }
}

/**
 * Uploads the file in the file upload field
 *
 * @param element the file upload field
 * @param filePath the path to the file to upload; the placeholders of the test storage are substituted
 * @param function the block that configures the action before it runs
 */
fun uploadFile(element: Element, filePath: String, function: (UploadFileAction.() -> Unit)? = null): ActionData {
    return runAction(UploadFileAction(element, filePath), function)
}

/**
 * Uploads the file in the file upload field of the current page that is named [elementName].
 *
 * The element is taken from the current page, so the step is broken when the page or the element
 * is not set.
 *
 * @param elementName the name of the file upload field on the current page
 * @param filePath the path to the file to upload; the placeholders of the test storage are substituted
 * @param function the block that configures the action before it runs
 */
@Deprecated("Use an Element class object instead of a string")
fun uploadFile(elementName: String, filePath: String, function: (UploadFileAction.() -> Unit)? = null): ActionData {
    val (element, result) = ActionHelper().getElement(elementName)
    if (element != null)
        return uploadFile(element, filePath, function)
    val name = Localization.get("UploadFileAction.DefaultName", File(ValueStorage.replace(filePath)).name, elementName)
    val time = System.currentTimeMillis()
    return ActionData(result!!, HashMap(), name, time, time)
}
