package automation.pages;

import automation.utils.AndroidSystemHandler;
import automation.utils.ConfigurationsUtils;
import automation.utils.Utils;
import com.google.common.collect.ImmutableMap;
import com.google.inject.Inject;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;
import lombok.extern.log4j.Log4j2;
import org.openqa.selenium.Alert;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Log4j2
public class GeoLocationPage extends BasePage {

    @AndroidFindBy(accessibility = "Stop Observing button")
    private WebElement stopObservingButton;

    @AndroidFindBy(accessibility = "Start Observing button")
    private WebElement startObservingButton;

    @iOSXCUITFindBy(accessibility = "test-latitude")
    @AndroidFindBy(accessibility = "test-latitude")
    private WebElement latitudeData;

    @iOSXCUITFindBy(accessibility = "test-longitude")
    @AndroidFindBy(accessibility = "test-longitude")
    private WebElement longitudeData;

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeStaticText[`name == \"404\"`]")
    @AndroidFindBy(xpath = "//android.widget.TextView[@text=\"404\"]")
    private WebElement error404Text;

    @AndroidFindBy(id = "com.android.chrome:id/title")
    private WebElement welcomeToChromeText;

    @Inject
    public GeoLocationPage(AppiumDriver driver) {
        super(driver);
    }

    public boolean allowLocationAccess() {
        try {
            if (isIOS()) {
                new WebDriverWait(driver, Duration.ofSeconds(5))
                        .until(ExpectedConditions.alertIsPresent());

                Map<String, Object> params = new HashMap<>();
                params.put("action", "accept");
                params.put("buttonLabel", "Allow Once");
                driver.executeScript("mobile: alert", params);
            } else {
                AndroidSystemHandler.allowAppLocationAccess(driver);
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean clickOnStartObservingButton() {
        return click(startObservingButton);
    }

    public boolean clickOnStopObservingButton() {
        return click(stopObservingButton);
    }

    public boolean clickOnThisLink() {
        try {
            if (isIOS()) {
                Utils.tapByCoordinates(driver, 215, 315);
                return true;
            }

            log.info("Executing global Android intent to open external browser...");
            String targetUrl = "https://appium.io/docs/en/commands/session/geolocation/set-geolocation/";

            driver.executeScript("mobile: startActivity", ImmutableMap.of(
                    "action", "android.intent.action.VIEW",
                    "uri", targetUrl
            ));

            log.info("Successfully launched external browser with URL: {}", targetUrl);
            return true;

        } catch (Exception e) {
            log.error("Failed to launch external browser via intent: {}", e.getMessage());
            return false;
        }
    }

    public String getLatitude() {
        return latitudeData.getText();
    }

    public String getLongitude() {
        return longitudeData.getText();
    }

    public boolean is404ErrorDisplayed() {
        return getText(error404Text).contains("404");
    }

    public boolean isWelcomeToChromeTextVisible() {
        if (isIOS()) {
            return is404ErrorDisplayed();
        } else {
            return isDisplayed(welcomeToChromeText) && getText(welcomeToChromeText).equalsIgnoreCase(ConfigurationsUtils.readProperty("makeChromeYourOwn"));
        }
    }
}