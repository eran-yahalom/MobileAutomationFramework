package automation.step_definitions;

import automation.components.FooterComponent;
import automation.pages.ProductsPage;
import com.google.inject.Inject;
import com.google.inject.Provider;
import io.cucumber.guice.ScenarioScoped;
import io.cucumber.java.en.And;
import io.cucumber.java.en.When;
import org.testng.Assert;

@ScenarioScoped
public class SocialMediaStepDefinition {

    private final Provider<FooterComponent> footerComponentProvider;
    private final Provider<ProductsPage> productsPageProvider;

    @Inject
    public SocialMediaStepDefinition(Provider<FooterComponent> footerComponentProvider, Provider<ProductsPage> productsPageProvider) {
        this.footerComponentProvider = footerComponentProvider;
        this.productsPageProvider = productsPageProvider;
    }

    @And("user scroll to footer")
    public void scrollToFooter() {
        Assert.assertTrue(productsPageProvider.get().scrollToText("Policy"));
    }

    @When("user clicks on social media {string} link")
    public void clickOnSocialMediaLink(String mediaMane) {
        Assert.assertTrue(footerComponentProvider.get().clickOnSelectedSocialMedia(mediaMane),
                "cant click on social media link");
    }
}
