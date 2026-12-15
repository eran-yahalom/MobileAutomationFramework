package automation.step_definitions;

import automation.components.MenuComponent;
import automation.pages.WebViewPage;
import com.google.inject.Inject;
import com.google.inject.Provider;
import io.cucumber.guice.ScenarioScoped;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;

@ScenarioScoped
public class WebViewStepDefinition {

    private final Provider<MenuComponent> menuComponentProvider;
    private final Provider<WebViewPage> webViewPageProvider;

    @Inject
    public WebViewStepDefinition(Provider<MenuComponent> menuComponentProvider, Provider<WebViewPage> webViewPageProvider) {
        this.menuComponentProvider = menuComponentProvider;
        this.webViewPageProvider = webViewPageProvider;
    }

    @When("user enters a URL: {string}")
    public void enterAURL(String URL) {
        Assert.assertTrue(webViewPageProvider.get().enterURL(URL),
                "Cant enter valid URL");
    }

    @And("user clicks on go to site button")
    public void clickOnGoToSiteButton() {
        Assert.assertTrue(webViewPageProvider.get().clickOnGoToSiteButton(),
                "Cant click on go to site button");
    }

    @Then("google logo is visible")
    public void googleLogoIsVisible() {
        Assert.assertTrue(webViewPageProvider.get().isGoogleHeaderVisible(),
                "We cant see google logo");
    }

    @Then("user should see the invalid site error message")
    public void isIncorrectSiteErrorTextVisible() {
        Assert.assertTrue(webViewPageProvider.get().isIncorrectSiteErrorVisible(),
                "Cant see invalid site error message");
    }

    @Then("user is in webview page")
    public void isWebViewPageVisible() {
        Assert.assertTrue(webViewPageProvider.get().isWebPageHeaderVisible(),
                "WebView page will not open");
    }
}

