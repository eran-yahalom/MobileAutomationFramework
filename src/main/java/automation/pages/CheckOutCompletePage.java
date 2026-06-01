package automation.pages;

import com.google.inject.Inject;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;
import org.openqa.selenium.WebElement;

public class CheckOutCompletePage extends BasePage {

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeStaticText[`name == \"CHECKOUT: COMPLETE!\"`]")
    @AndroidFindBy(uiAutomator = "new UiSelector().text(\"Checkout Complete\")")
    private WebElement checkoutCompleteTitle;

    @iOSXCUITFindBy(accessibility = "test-BACK HOME")
    @AndroidFindBy(accessibility = "test-BACK HOME")
    private WebElement backHomeButton;

    @Inject
    public CheckOutCompletePage(AppiumDriver driver) {
        super(driver);
    }

    public boolean isCheckoutCompleteTitleDisplayed() {
        return isDisplayed(checkoutCompleteTitle);
    }

    public boolean clickContinueShoppingButton() {
        return click(backHomeButton);
    }
}
