package automation.components;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;
import io.cucumber.guice.ScenarioScoped;
import jakarta.inject.Inject;
import lombok.extern.log4j.Log4j2;
import org.openqa.selenium.Point;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.remote.RemoteWebElement;

import java.util.Map;

@Log4j2
@ScenarioScoped
public class HeaderComponent extends BaseComponent {

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeOther[`name == \"test-Menu\"`]")
    @AndroidFindBy(accessibility = "test-Menu")
    private WebElement menuButton;

    @AndroidFindBy(uiAutomator = "new UiSelector().className(\"android.widget.ImageView\").instance(3)")
    @iOSXCUITFindBy(xpath = "//XCUIElementTypeOther[@name='test-Cart']") // לחזור למזהה המקורי והנקי
    private WebElement cartButton;

    @iOSXCUITFindBy(accessibility = "test-Modal Selector Button")
    @AndroidFindBy(accessibility = "test-Modal Selector Button")
    private WebElement sortButton;

    @iOSXCUITFindBy(accessibility = "assets/src/img/swag-labs-logo.png")
    @AndroidFindBy(uiAutomator = "new UiSelector().className(\"android.widget.ImageView\").instance(0)")
    private WebElement topHeader;

    @iOSXCUITFindBy(xpath = "//XCUIElementTypeOther[@name='test-Cart']//XCUIElementTypeOther[@label]")
    @AndroidFindBy(xpath = "//android.view.ViewGroup[@content-desc=\"test-Cart\"]/android.view.ViewGroup/android.widget.TextView")
    private WebElement cartBadgeCount;

    @iOSXCUITFindBy(accessibility = "Name (A to Z)")
    @AndroidFindBy(uiAutomator = "new UiSelector().text(\"Name (A to Z)\")")
    private WebElement nameAscSortOption;

    @iOSXCUITFindBy(accessibility = "Name (Z to A)")
    @AndroidFindBy(uiAutomator = "new UiSelector().text(\"Name (Z to A)\")")
    private WebElement nameDescSortOption;

    @iOSXCUITFindBy(accessibility = "Price (low to high)")
    @AndroidFindBy(uiAutomator = "new UiSelector().text(\"Price (low to high)\")")
    private WebElement priceAscSortOption;

    @iOSXCUITFindBy(accessibility = "Price (high to low)\"")
    @AndroidFindBy(uiAutomator = "new UiSelector().text(\"Price (high to low)\")")
    private WebElement priceDescSortOption;

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeOther[`name == \"Cancel\"`][2]")
    @AndroidFindBy(uiAutomator = "new UiSelector().text(\"Cancel\")")
    private WebElement cancelButton;

    @iOSXCUITFindBy(accessibility = "test-Toggle")
    @AndroidFindBy(accessibility = "test-Toggle")
    private WebElement toggle;

    @Inject
    public HeaderComponent(AppiumDriver driver) {
        super(driver);
    }

    public void checkUsernameVisibility() {
        waitForVisibility(menuButton);
    }

    public void checkCartButtonVisibility() {
        waitForVisibility(topHeader);
    }

    public boolean clickOnMenuButton() {
        try {
            if (driver instanceof io.appium.java_client.android.AndroidDriver) {
                menuButton.click();
            } else {
                log.info("Executing native Apple tap for Menu Button...");

                // 1. שליפת ה-ID הנייטיבי של כפתור התפריט
                String elementId = ((org.openqa.selenium.remote.RemoteWebElement) menuButton).getId();

                // 2. הרצת הטאפ ישירות על מרכז ה-ID של הרכיב (0,0 ממרכזו)
                driver.executeScript("mobile: tap", Map.of(
                        "elementId", elementId,
                        "x", 10,
                        "y", 30
                ));
                log.info("Successfully tapped Menu Button via native element script");
            }
            return true;
        } catch (Exception e) {
            log.error("Native menu button tap failed: {}", e.getMessage());
            return false;
        }
    }

    public boolean clickOnCartIcon() {
        try {
            try {
                Thread.sleep(2000);
            } catch (InterruptedException ignored) {
            }

            if (driver instanceof io.appium.java_client.android.AndroidDriver) {
                cartButton.click();
            } else {
                // שליפת מימדי המסך של ה-iPhone הנוכחי
                org.openqa.selenium.Dimension screenSize = driver.manage().window().getSize();

                // חישוב נקודה קבועה בתוך אזור העגלה (למשל: 88% מהרוחב, ו-65 פיקסלים מלמעלה)
                int clickX = (int) (screenSize.getWidth() * 0.88);
                int clickY = 65;

                System.out.println("Clicking absolute screen coordinates: X=" + clickX + ", Y=" + clickY);

                // לחיצה ישירה על קורדינטת המסך בלי לערב שום אלמנט בעייתי
                driver.executeScript("mobile: tap", Map.of(
                        "x", clickX,
                        "y", clickY
                ));
            }
            return true;
        } catch (Exception e) {
            System.out.println("Native element tap failed: " + e.getMessage());
            return false;
        }
    }

    public String getCartBadgeNumber() {
        String badgeText = getText(cartBadgeCount);
        return (badgeText == null || badgeText.isBlank()) ? "0" : badgeText;
    }

    public boolean clickOnSortButton() {
        return click(sortButton);
    }

    public boolean clickOnNameAscSortOption() {
        return click(nameAscSortOption);
    }

    public boolean clickOnNameDescSortOption() {
        return click(nameDescSortOption);
    }

    public boolean clickOnPriceAscSortOption() {
        return click(priceAscSortOption);
    }

    public boolean clickOnPriceDescSortOption() {
        return click(priceDescSortOption);
    }

    public boolean selectSortOption(String sortType) {
        Map<String, java.util.function.Supplier<Boolean>> sortActions = Map.of(
                "name (low to high)", () -> clickOnNameAscSortOption(),
                "name (high to low)", () -> clickOnNameDescSortOption(),
                "Price (low to high)", () -> clickOnPriceAscSortOption(),
                "Price (high to low)", () -> clickOnPriceDescSortOption()
        );

        java.util.function.Supplier<Boolean> action = sortActions.get(sortType);

        if (action != null) {
            try {
                return action.get();
            } catch (Exception e) {
                log.error("Failed to execute sort action for: {}. Error: {}", sortType, e.getMessage());
                return false;
            }
        } else {
            log.info("Unknown sort option type requested: {}", sortType);
            return false;
        }
    }

    public boolean clickOnCancelButton() {
        return click(cancelButton);
    }

    public boolean clickOnToggle() {
        return click(toggle);
    }

    public boolean isToggleButtonEnabled() {
        return isEnabled(toggle);
    }

    public boolean isButtonEnabled(String status, WebElement element) {
        if (status.equalsIgnoreCase("Enabled")) {
            return isEnabled(element);
        } else {
            return !isEnabled(element);
        }
    }

    public boolean isCartButtonEnabled(String status) {
        return isButtonEnabled(status, cartButton);
    }

    public boolean isMenuButtonEnabled(String status) {
        return isButtonEnabled(status, menuButton);
    }

    public boolean isToggleButtonEnabled(String status) {
        return isButtonEnabled(status, toggle);
    }
}