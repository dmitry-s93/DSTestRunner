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

package action.actions

import action.ActionData
import action.ActionResult
import action.ActionStatus
import action.actions.mobile.SetNetworkSpeedAction
import action.actions.web.CloseWindowAction
import action.actions.web.ExecuteJavaScriptAction
import action.actions.web.GetUrlValueAction
import action.actions.web.OpenBrowserAction
import action.actions.web.SetPageAction
import action.actions.mobile.SwipeElementAction
import action.helper.Direction
import action.helper.NetworkSpeed
import test.RecordingReporter
import test.testBuilder
import test.withReporter
import test.element.Locator
import test.element.LocatorType
import test.page.Element
import test.page.Page
import test.page.PageData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Checks the parameters of the actions of the framework: the types of the values, the keys that are
 * not written for an empty value and the strings that reach the report of the step.
 */
class ActionParametersTest {
    private val element = Element(Locator("//input[@name='user']", LocatorType.XPATH), "User field")
    private val page = Page(PageData("Login page"))

    @Test
    fun isExistWithoutWaitHasNoWaitKey() {
        val parameters = IsExistAction(element).getParameters()

        assertFalse(parameters.containsKey("waitAtMostMillis"), "The null value must not be written: $parameters")
        assertEquals("User field", parameters["elementName"])
        assertEquals("//input[@name='user']", parameters["elementLocator"])
    }

    @Test
    fun isExistKeepsTheWaitAsANumber() {
        val action = IsExistAction(element)
        action.waitAtMostMillis = 1500L

        val parameters = action.getParameters()

        assertEquals(1500L, parameters["waitAtMostMillis"])
        assertTrue(parameters["waitAtMostMillis"] is Long, "The wait must stay a number: ${parameters["waitAtMostMillis"]}")
    }

    @Test
    fun checkLoadPageWithoutIdentifierHasNoIdentifierKey() {
        val parameters = CheckLoadPageAction(page).getParameters()

        assertFalse(parameters.containsKey("pageIdentifier"), "The null identifier must not be written: $parameters")
        assertEquals("Login page", parameters["pageName"])
        assertFalse(parameters.containsKey("pageUrl"), "The null URL must not be written: $parameters")
    }

    @Test
    fun checkLoadPageWithoutScreenshotHasNoCollections() {
        val parameters = CheckLoadPageAction(page).getParameters()

        assertFalse(parameters.containsKey("ignoredElements"), "The empty collection must not be written: $parameters")
        assertFalse(parameters.containsKey("ignoredRectangles"), "The empty collection must not be written: $parameters")
        assertFalse(parameters.containsKey("screenshotAreas"), "The empty collection must not be written: $parameters")
    }

    @Test
    fun checkLoadPageKeepsTheIdentifierAsTheLocatorValue() {
        val pageData = PageData("Login page", identifier = Locator("//body[@id='login']", LocatorType.XPATH))

        val parameters = CheckLoadPageAction(Page(pageData)).getParameters()

        assertEquals("//body[@id='login']", parameters["pageIdentifier"])
    }

    @Test
    fun waitTimeKeepsTheTimeAsANumber() {
        val parameters = WaitTimeAction(500L).getParameters()

        assertEquals(500L, parameters["millis"])
        assertTrue(parameters["millis"] is Long, "The time must stay a number: ${parameters["millis"]}")
    }

    @Test
    fun setFieldValueKeepsTheSequenceModeAsABoolean() {
        val action = SetFieldValueAction(element, "text")

        val parameters = action.getParameters()

        assertEquals(false, parameters["sequenceMode"])
        assertEquals("text", parameters["value"])
        assertEquals("User field", parameters["elementName"])
    }

    @Test
    fun checkElementValueKeepsTheWaitFlagAndTheRegexFlag() {
        val action = CheckElementValueAction(element, "text")

        val parameters = action.getParameters()

        assertEquals(false, parameters["waitForExpectedValue"])
        assertFalse(parameters.containsKey("regexMode"), "The false flag must not be written: $parameters")
        assertFalse(parameters.containsKey("elementValue"), "The null value must not be written: $parameters")
        assertEquals("text", parameters["expectedValue"])

        val configured = CheckElementValueAction(element, "text")
        configured.waitForExpectedValue()
        configured.regexMode()
        val configuredParameters = configured.getParameters()
        assertEquals(true, configuredParameters["waitForExpectedValue"])
        assertEquals(true, configuredParameters["regexMode"])
    }

    @Test
    fun checkInputFieldKeepsTheMaxSizeAsANumber() {
        val action = CheckInputFieldAction(element)
        action.maxSize = 20

        val parameters = action.getParameters()

        assertEquals(20, parameters["maxSize"])
        assertTrue(parameters["maxSize"] is Int, "The size must stay a number: ${parameters["maxSize"]}")
        assertFalse(parameters.containsKey("doNotCheckAllowedChars"), "The false flag must not be written: $parameters")
    }

    @Test
    fun setValueToStorageWritesTheDisplayNameOfTheElement() {
        val action = SetValueToStorageAction("Login", null, element, null)

        val parameters = action.getParameters()

        assertEquals("User field", parameters["elementName"])
        assertEquals("Login", parameters["name"])
        assertFalse(parameters.containsKey("value"), "The null value must not be written: $parameters")
        assertFalse(parameters.containsKey("elementLocator"), "The not resolved locator must not be written: $parameters")
        assertFalse(parameters.containsKey("attributeName"), "The null attribute must not be written: $parameters")
    }

    @Test
    fun setValueToStorageWithoutElementWritesNoElementKeys() {
        val action = SetValueToStorageAction("Login", "user@example.org", null, null)

        val parameters = action.getParameters()

        assertEquals("user@example.org", parameters["value"])
        assertFalse(parameters.containsKey("elementName"), "The absent element must not be written: $parameters")
    }

    @Test
    fun swipeElementWritesTheNameOfTheDirection() {
        val parameters = SwipeElementAction(element, Direction.UP).getParameters()

        assertEquals("UP", parameters["direction"])
    }

    @Test
    fun setNetworkSpeedWritesTheNameOfTheMode() {
        val parameters = SetNetworkSpeedAction(NetworkSpeed.LTE).getParameters()

        assertEquals("LTE", parameters["networkSpeed"])
    }

    @Test
    fun actionWithoutParametersHasAnEmptyMap() {
        assertTrue(action.actions.mobile.CloseAppAction().getParameters().isEmpty())
        assertTrue(action.actions.mobile.OpenAppAction().getParameters().isEmpty())
        assertTrue(action.actions.web.CloseBrowserAction().getParameters().isEmpty())
        assertTrue(NavigateBackAction().getParameters().isEmpty())
    }

    @Test
    fun parametersOfTheStepReachTheReportAsStrings() {
        lateinit var reporter: RecordingReporter
        val data = ActionData(
            ActionResult(ActionStatus.PASSED),
            mapOf(
                "pageName" to "Login page",
                "ignoredElements" to setOf(Locator("//div[@id='menu']", LocatorType.XPATH)),
                "ignoredRectangles" to setOf(java.awt.Rectangle(0, 0, 10, 10)),
                "waitAtMostMillis" to 1500L
            ),
            "Checking the page",
            System.currentTimeMillis(),
            System.currentTimeMillis()
        )

        withReporter {
            testBuilder("TEST_PARAMETERS") {
                step("01", data)
            }
            reporter = RecordingReporter.forTest("TEST_PARAMETERS")
        }

        val parameters = assertNotNull(reporter.step("TEST_PARAMETERS.01")).parameters
        assertEquals("Login page", parameters["pageName"])
        assertEquals("[\"//div[@id='menu']\"]", parameters["ignoredElements"])
        assertEquals("[{\"x\":0,\"width\":10,\"y\":0,\"height\":10}]", parameters["ignoredRectangles"])
        assertEquals("1500", parameters["waitAtMostMillis"])
    }

    @Test
    fun keysOfTheParametersOfTheActionsAreTheSame() {
        val keys = HashMap<String, Set<String>>()
        keys["click"] = ClickAction(element).getParameters().keys
        keys["checkElementValue"] = CheckElementValueAction(element, "text").getParameters().keys
        keys["checkInputField"] = CheckInputFieldAction(element).getParameters().keys
        keys["isEnabled"] = IsEnabledAction(element).getParameters().keys
        keys["isDisabled"] = IsDisabledAction(element).getParameters().keys
        keys["isExist"] = IsExistAction(element).getParameters().keys
        keys["isNotExist"] = IsNotExistAction(element).getParameters().keys
        keys["setFieldValue"] = SetFieldValueAction(element, "text").getParameters().keys
        keys["setSelectValue"] = SetSelectValueAction(element, "text").getParameters().keys
        keys["uploadFile"] = UploadFileAction(element, "file.txt").getParameters().keys
        keys["performTouchAction"] = PerformTouchAction(element).getParameters().keys
        keys["swipeElement"] = SwipeElementAction(element, Direction.UP).getParameters().keys
        keys["setValueToStorage"] = SetValueToStorageAction("Login", "value", null, "text").getParameters().keys
        keys["waitTime"] = WaitTimeAction(1L).getParameters().keys
        keys["checkLoadPage"] = CheckLoadPageAction(page).getParameters().keys
        keys["executeSql"] = ExecuteSqlAction("Db").getParameters().keys
        keys["executeJavaScript"] = ExecuteJavaScriptAction().getParameters().keys
        keys["getUrlValue"] = GetUrlValueAction("alias").getParameters().keys
        keys["setPage"] = SetPageAction(page).getParameters().keys
        keys["openBrowser"] = OpenBrowserAction(page, driver.web.BrowserType.CHROME).getParameters().keys
        keys["closeWindow"] = CloseWindowAction(page).getParameters().keys
        keys["switchToWindow"] = action.actions.web.SwitchToWindowAction(page).getParameters().keys
        keys["setNetworkSpeed"] = SetNetworkSpeedAction(NetworkSpeed.FULL).getParameters().keys
        keys["setLocation"] = action.actions.mobile.SetLocationAction(1.0, 2.0).getParameters().keys
        keys["checkLocation"] = action.actions.mobile.CheckLocationAction(1.0, 2.0).getParameters().keys
        keys["checkAlertText"] = action.actions.mobile.CheckAlertTextAction("text").getParameters().keys
        keys["acceptAlert"] = action.actions.mobile.AcceptAlertAction(null).getParameters().keys
        keys["dismissAlert"] = action.actions.mobile.DismissAlertAction(null).getParameters().keys
        keys["installApp"] = action.actions.mobile.InstallAppAction(null).getParameters().keys
        keys["activateApp"] = action.actions.mobile.ActivateAppAction(null).getParameters().keys
        keys["terminateApp"] = action.actions.mobile.TerminateAppAction(null).getParameters().keys
        keys["removeApp"] = action.actions.mobile.RemoveAppAction(null).getParameters().keys
        keys["isAppInstalled"] = action.actions.mobile.IsAppInstalledAction(null).getParameters().keys
        keys["disableDataConnection"] = action.actions.mobile.DisableDataConnectionAction().getParameters().keys
        keys["enableDataConnection"] = action.actions.mobile.EnableDataConnectionAction().getParameters().keys
        keys["importUser"] = ImportUserAction("User", "prefix").getParameters().keys

        assertEquals(setOf("elementName", "elementLocator"), keys["click"])
        assertEquals(setOf("elementName", "elementLocator"), keys["isEnabled"])
        assertEquals(setOf("elementName", "elementLocator"), keys["isDisabled"])
        assertEquals(setOf("elementName", "elementLocator"), keys["performTouchAction"])
        assertEquals(setOf("elementName", "elementLocator"), keys["isExist"])
        assertEquals(setOf("elementName", "elementLocator"), keys["isNotExist"])
        assertEquals(
            setOf("elementName", "elementLocator", "expectedValue", "waitForExpectedValue"),
            keys["checkElementValue"]
        )
        assertEquals(setOf("elementName", "elementLocator"), keys["checkInputField"])
        assertEquals(setOf("elementName", "elementLocator", "value", "sequenceMode"), keys["setFieldValue"])
        assertEquals(setOf("elementName", "elementLocator", "value"), keys["setSelectValue"])
        assertEquals(setOf("elementName", "elementLocator", "file"), keys["uploadFile"])
        assertEquals(setOf("elementName", "elementLocator", "direction"), keys["swipeElement"])
        assertEquals(setOf("name", "value", "attributeName"), keys["setValueToStorage"])
        assertEquals(setOf("millis"), keys["waitTime"])
        assertEquals(setOf("pageName"), keys["checkLoadPage"])
        assertEquals(setOf("database"), keys["executeSql"])
        assertEquals(emptySet(), keys["executeJavaScript"])
        assertEquals(setOf("alias"), keys["getUrlValue"])
        assertEquals(setOf("pageName"), keys["setPage"])
        // The URL of the configuration is empty in the test, so the URL of the page is empty.
        assertEquals(setOf("pageName", "pageUrl"), keys["openBrowser"])
        assertEquals(setOf("pageName"), keys["closeWindow"])
        assertEquals(setOf("pageName"), keys["switchToWindow"])
        assertEquals(setOf("networkSpeed"), keys["setNetworkSpeed"])
        assertEquals(setOf("latitude", "longitude"), keys["setLocation"])
        assertEquals(
            setOf(
                "expectedLatitude", "expectedLongitude", "currentLatitude", "currentLongitude",
                "distanceBetweenPoints", "maxDistanceInMeters"
            ),
            keys["checkLocation"]
        )
        assertEquals(setOf("text"), keys["checkAlertText"])
        assertEquals(emptySet(), keys["acceptAlert"])
        assertEquals(emptySet(), keys["dismissAlert"])
        assertEquals(emptySet(), keys["installApp"])
        assertEquals(emptySet(), keys["activateApp"])
        assertEquals(emptySet(), keys["terminateApp"])
        assertEquals(emptySet(), keys["removeApp"])
        assertEquals(emptySet(), keys["isAppInstalled"])
        assertEquals(emptySet(), keys["disableDataConnection"])
        assertEquals(emptySet(), keys["enableDataConnection"])
        assertEquals(setOf("user"), keys["importUser"])
    }

    @Test
    fun parametersOfTheMissingElementAreEmpty() {
        val data = setValueToStorage("Login", elementName = "Absent element")

        assertEquals(ActionStatus.BROKEN, data.actionResult.getStatus())
        assertTrue(data.actionParameters.isEmpty(), "The parameters must be empty: ${data.actionParameters}")
        assertNull(data.screenshot)
    }
}
