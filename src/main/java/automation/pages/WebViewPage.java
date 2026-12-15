package automation.pages;

import automation.utils.ConfigurationsUtils;
import com.google.inject.Inject;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;
import lombok.extern.log4j.Log4j2;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

@Log4j2
public class WebViewPage extends BasePage {

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeStaticText[`name == \"WEBVIEW SELECTION\"`]")
    private WebElement webViewPageHeader;

    @iOSXCUITFindBy(accessibility = "test-enter a https url here...")
    private WebElement enterUrlTextField;

    @iOSXCUITFindBy(accessibility = "test-GO TO SITE")
    private WebElement goToSiteButton;

    @iOSXCUITFindBy(accessibility = "Please provide a correct https url")
    private WebElement errorMessageText;

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeImage[`name == \"Google\"`]")
    private WebElement googleNameText;

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeStaticText[`name == \"Sign in\"`]")
    private WebElement googleSignInButton;

    @Inject
    public WebViewPage(AppiumDriver driver) {
        super(driver);
    }

    public boolean enterURL(String url) {
        try {
            wait.until(ExpectedConditions.visibilityOf(enterUrlTextField)).sendKeys(url);
            return true;
        } catch (Exception e) {
            log.error("Failed to enter URL: " + url, e);
            return false;
        }
    }

    public boolean clickOnGoToSiteButton() {
        try {
            return click(goToSiteButton);
        } catch (Exception e) {
            log.error("Failed to click on button");
            return false;
        }
    }

    public boolean isGoogleHeaderVisible() {
        try {
            wait.until(ExpectedConditions.visibilityOf(googleNameText));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isIncorrectSiteErrorVisible() {
        try {
            return ConfigurationsUtils.readProperty("incorrectSiteErrorMessage").equals(getText(errorMessageText));
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isWebPageHeaderVisible() {
        try {
            return webViewPageHeader.getText().equals(ConfigurationsUtils.readProperty("webViewPageHeader"));
        } catch (Exception e) {
            return false;
        }
    }
}
