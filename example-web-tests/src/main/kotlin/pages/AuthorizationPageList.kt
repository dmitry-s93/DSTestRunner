package pages

import pages.saucedemo.LoginPage
import test.element.Locator
import test.page.PageData

object AuthorizationPageList {
    val loginPage = LoginPage(
        PageData(
            pageName = "Login",
            urlPath = "",
            identifier = Locator("//input[@id='login-button']"),
            description = "Login page",
        )
    )
}