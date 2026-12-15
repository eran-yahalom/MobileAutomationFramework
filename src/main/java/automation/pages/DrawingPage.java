package automation.pages;

import automation.utils.AndroidSystemHandler;
import automation.utils.DrawingUtils;
import com.google.inject.Inject;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;
import lombok.extern.log4j.Log4j2;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

@Log4j2
public class DrawingPage extends BasePage {

    @iOSXCUITFindBy(accessibility = "test-SAVE")
    @AndroidFindBy(accessibility = "test-SAVE")
    private WebElement saveButton;

    @iOSXCUITFindBy(accessibility = "test-CLEAR")
    @AndroidFindBy(accessibility = "test-CLEAR")
    private WebElement clearButton;

    @Inject
    public DrawingPage(AppiumDriver driver) {
        super(driver);
    }

    public boolean clickOnSaveButton() {
        return click(saveButton);
    }

    public boolean clickOnClearButton() {
        return click(clearButton);
    }

    public boolean drow() {
        log.info("Starting to draw on the pad using screen percentages...");
        delayForMobileDomRefresh(); // מבטיח שהמסך יציב לחלוטין לפני הנגיעה הראשונה

        DrawingUtils.drawOnDrawingPadByScreenSize(driver);
        return true;
    }

    public boolean drowXSignature() {
        log.info("Drawing X signature using screen percentages...");
        delayForMobileDomRefresh();

        DrawingUtils.drawXSignatureByScreenSize(driver);
        return true;
    }

    public boolean saveDrawingPopUp() {
        try {
            WebDriverWait shortWait = new WebDriverWait(driver, Duration.ofSeconds(3));
            By androidOkButton = By.id("android:id/button1");

            shortWait.until(ExpectedConditions.elementToBeClickable(androidOkButton)).click();
            log.info("Successfully clicked OK on drawing saved pop-up.");
            return true;
        } catch (Exception e) {
            try {
                AndroidSystemHandler.closeAlert(driver);
                return true;
            } catch (Exception ex) {
                log.warn("Could not bypass drawing pop-up using standard handlers. Proceeding anyway.");
                return false;
            }
        }
    }
}