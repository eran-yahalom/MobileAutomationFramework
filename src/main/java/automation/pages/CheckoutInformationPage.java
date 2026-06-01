package automation.pages;

import com.google.inject.Inject;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;
import lombok.extern.log4j.Log4j2;
import org.openqa.selenium.WebElement;

@Log4j2
public class CheckoutInformationPage extends BasePage {

    @iOSXCUITFindBy(accessibility = "test-First Name")
    @AndroidFindBy(accessibility = "test-First Name")
    private WebElement firstName;

    @iOSXCUITFindBy(accessibility = "test-Last Name")
    @AndroidFindBy(accessibility = "test-Last Name")
    private WebElement lastName;

    @AndroidFindBy(accessibility = "Address Line 1* input field")
    private WebElement addressLine1Field;

    @AndroidFindBy(accessibility = "Address Line 2 input field")
    private WebElement addressLine2Field;

    @AndroidFindBy(accessibility = "City* input field")
    private WebElement cityField;

    @AndroidFindBy(accessibility = "State/Region input field")
    private WebElement stateRegionField;

    @iOSXCUITFindBy(accessibility = "test-Zip/Postal Code")
    @AndroidFindBy(accessibility = "test-Zip/Postal Code")
    private WebElement zipCodeField;

    @AndroidFindBy(accessibility = "Country* input field")
    private WebElement countryField;

    @iOSXCUITFindBy(accessibility = "test-CONTINUE")
    @AndroidFindBy(accessibility = "test-CONTINUE")
    private WebElement continueButton;

    @iOSXCUITFindBy(accessibility = "test-CANCEL")
    @AndroidFindBy(accessibility = "test-CANCEL")
    private WebElement cancelButton;

    @Inject
    public CheckoutInformationPage(AppiumDriver driver) {
        super(driver);
    }

    public boolean enterFirstName(String fName) {
        return enterDetails(firstName, fName);
    }

    public boolean enterLastName(String lName){
        return enterDetails(lastName, lName);
    }

    public boolean enterAddressLine1(String addressLine1) {
        return enterDetails(addressLine1Field, addressLine1);
    }



    public boolean enterAddressLine2(String addressLine2) {
        return enterDetails(addressLine2Field, addressLine2);
    }

    public boolean enterCity(String city) {
        return enterDetails(cityField, city);
    }

    public boolean enterStateRegion(String stateRegion) {
        return enterDetails(stateRegionField, stateRegion);
    }

    public boolean enterZipCode(String zipCode) {
        return enterDetails(zipCodeField, zipCode);
    }

    public boolean enterCountry(String country) {
        return enterDetails(countryField, country);
    }

    public boolean clickOnContinueButton() {
        try {
            click(continueButton);
            return true;
        } catch (Exception e) {
            log.error("Failed to click To Payment button: {}", e.getMessage());
            return false;
        }
    }

    public boolean scrollToCityField() {
        try {
            scrollToText("Zip Code*");
            return true;
        } catch (Exception e) {
            log.error("Failed to scroll to City field: {}", e.getMessage());
            return false;
        }
    }

    public boolean scrollToEnd() {
        try {
            scrollDown();
            return true;
        } catch (Exception e) {
            log.error("Failed to scroll down: {}", e.getMessage());
            return false;
        }
    }

    public boolean clickOnCancelButton() {
        scrollToText("CANCEL");
        return click(cancelButton);
    }
}
