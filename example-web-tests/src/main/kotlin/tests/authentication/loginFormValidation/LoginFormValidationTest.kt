package tests.authentication.loginFormValidation

import action.actions.web.closeBrowser
import action.actions.web.openBrowser
import pages.AuthorizationPageList.Companion.loginPage
import reporter.allure.Allure
import reporter.allure.SeverityLevel
import test.TestBuilder
import test.TestCase
import test.TestSuite
import tests.authentication.loginFormValidation.steps.inputFieldValidation
import tests.authentication.loginFormValidation.steps.unsuccessfulLoginAttempts

@TestCase(id = "TEST_02", name = "Login Form Validation")
@TestSuite("Authentication", "User Login")
@Allure(description = "Test for checking negative cases at user login", severity = SeverityLevel.CRITICAL)
class LoginFormValidationTest : TestBuilder() {
    override fun execute() {
        before {
            step("01_before", openBrowser(loginPage))
        }
        inputFieldValidation("01", "Input field validation")
        unsuccessfulLoginAttempts("02", "Unsuccessful login attempts")
        after {
            step("01_after", closeBrowser())
        }
    }
}
