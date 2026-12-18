package automation.pages;

import automation.utils.ConfigurationsUtils;
import com.google.inject.Inject;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;
import lombok.extern.log4j.Log4j2;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

@Log4j2
public class WebViewPage extends BasePage {

    @AndroidFindBy(uiAutomator = "new UiSelector().text(\"WEBVIEW SELECTION\")")
    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeStaticText[`name == \"WEBVIEW SELECTION\"`]")
    private WebElement webViewPageHeader;

    @AndroidFindBy(accessibility = "test-enter a https url here...")
    @iOSXCUITFindBy(accessibility = "test-enter a https url here...")
    private WebElement enterUrlTextField;

    @AndroidFindBy(accessibility = "test-GO TO SITE")
    @iOSXCUITFindBy(accessibility = "test-GO TO SITE")
    private WebElement goToSiteButton;

    @AndroidFindBy(uiAutomator = "new UiSelector().text(\"Please provide a correct https url\")")
    @iOSXCUITFindBy(accessibility = "Please provide a correct https url")
    private WebElement errorMessageText;

    @AndroidFindBy(accessibility = "Google")
    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeImage[`name == \"Google\"`]")
    private WebElement googleNameText;

    @AndroidFindBy(uiAutomator = "new UiSelector().text(\"כניסה\")")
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
