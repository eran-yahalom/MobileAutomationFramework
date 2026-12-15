package automation.components;

import com.google.inject.Inject;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;
import io.cucumber.guice.ScenarioScoped;
import lombok.extern.log4j.Log4j2;
import org.openqa.selenium.WebElement;

import java.util.List;

import static automation.utils.Utils.delayForMobileDomRefresh;

@Log4j2
@ScenarioScoped
public class MenuComponent extends BaseComponent {
    @iOSXCUITFindBy(xpath = "//XCUIElementTypeOther[@name='test-ALL ITEMS' or @name='test-WEBVIEW' or @name='test-GEO LOCATION' or @name='test-QR CODE SCANNER' or @name='test-GEO LOCATION' or @name='test-DRAWING' or @name='test-ABOUT' or @name='test-LOGOUT' or @name='test-RESET APP STATE']")
    @AndroidFindBy(xpath = "//android.widget.TextView[@text='ALL ITEMS' or @text='WEBVIEW' or @text='QR CODE SCANNER' or @text='GEO LOCATION' or @text='DRAWING' or @text='ABOUT' or @text='LOGOUT' or @text='RESET APP STATE']")
    private List<WebElement> allMenuItems;

    @Inject
    public MenuComponent(AppiumDriver driver) {
        super(driver);
    }

    public boolean clickOnMenuItem(String itemName) {
        log.info("Searching for menu item containing: '{}'", itemName);

        delayForMobileDomRefresh();

        for (WebElement item : allMenuItems) {
            String itemText = item.getText();

            if (itemText != null && itemText.toLowerCase().contains(itemName.toLowerCase())) {
                log.info("Found matching menu item: '{}'. Clicking it...", itemText);
                return click(item);
            }
        }

        log.error("Menu item '{}' was not found in the menu list!", itemName);
        return false;
    }
}
