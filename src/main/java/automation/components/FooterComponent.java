package automation.components;

import com.google.inject.Inject;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;
import lombok.extern.log4j.Log4j2;
import org.openqa.selenium.WebElement;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Log4j2
public class FooterComponent extends BaseComponent {

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeOther[`name == \"\uF099 \uF09A \uF0D5 \uF0E1\"`]")
    private List<WebElement> socialMediaLinks;

    @iOSXCUITFindBy(accessibility = "© 2026 Sauce Labs. All Rights Reserved.")
    private WebElement allRightsText;

    @Inject
    public FooterComponent(AppiumDriver driver) {
        super(driver);
    }

    public boolean clickOnSelectedSocialMedia(String mediaName) {
        if (mediaName == null) return false;

        try {
            switch (mediaName.toLowerCase()) {
                case "twitter" -> tapCoordinateIOS(driver, 43, 549);
                case "facebook" -> tapCoordinateIOS(driver, 146, 549);
                case "google" -> tapCoordinateIOS(driver, 250, 549);
                case "linkedin" -> tapCoordinateIOS(driver, 353, 549);
                default -> {
                    log.warn("Unknown social media platform: {}", mediaName);
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            log.error("Error tapping social media icon: {}", mediaName, e);
            return false;
        }
    }

    public void tapCoordinateIOS(AppiumDriver driver, int x, int y) {
        Map<String, Object> args = new HashMap<>();
        args.put("x", x);
        args.put("y", y);
        driver.executeScript("mobile: tap", args);
    }
}
