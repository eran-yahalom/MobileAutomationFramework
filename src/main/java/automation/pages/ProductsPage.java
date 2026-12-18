package automation.pages;

import automation.utils.ConfigurationsUtils;
import automation.utils.Utils;
import com.google.inject.Inject;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;
import org.openqa.selenium.WebElement;

import java.util.List;


public class ProductsPage extends BasePage {

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeStaticText[`name == \"PRODUCTS\"`]")
    @AndroidFindBy(uiAutomator = "new UiSelector().text(\"PRODUCTS\")")
    private WebElement productsHeaderContainer;

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeOther[`name == \"test-Item\"`]")
    @AndroidFindBy(accessibility = "store item")
    private List<WebElement> productItems;

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeStaticText[`name == \"test-Item title\"`]")
    @AndroidFindBy(accessibility = "store item text")
    private List<WebElement> productNames;

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeStaticText[`name == \"test-Price\"`]")
    @AndroidFindBy(accessibility = "store item price")
    private List<WebElement> productPrices;

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeOther[`name == \"test-ADD TO CART\"`]")
    @AndroidFindBy(uiAutomator = "new UiSelector().description(\"test-ADD TO CART\").instance(0)")
    private WebElement addToCartButton;

    @iOSXCUITFindBy(accessibility = "test-REMOVE")
    @AndroidFindBy(uiAutomator = "new UiSelector().description(\"test-REMOVE\")")
    private WebElement removeButton;

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeOther[`name == \"test-Item\"`]")
    @AndroidFindBy(xpath = "(//android.view.ViewGroup[@content-desc=\"test-Item\"])")
    private List<WebElement> products;

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeOther[`name == \"test-ADD TO CART\"`]")
    @AndroidFindBy(xpath = "(//android.view.ViewGroup[@content-desc=\"test-ADD TO CART\"])")
    private List<WebElement> addToCrtButtons;

    @iOSXCUITFindBy(accessibility = "test-REMOVE")
    @AndroidFindBy(accessibility = "test-REMOVE")
    private List<WebElement> removeButtons;


    @Inject
    public ProductsPage(AppiumDriver driver) {
        super(driver);
    }

    public boolean isPageHeaderCorrect() {
        return getText(productsHeaderContainer).equals(ConfigurationsUtils.readProperty("productsPageHeader"));
    }

    public boolean addProductToCart(String productName) {
        try {
            if (productItems.isEmpty()) {
                return false;
            }
            for (WebElement product : productItems) {
                String pName = product.findElement(AppiumBy.iOSClassChain("**/XCUIElementTypeStaticText[`name == 'test-Item title'`]")).getText();
                WebElement button = product.findElement(AppiumBy.iOSClassChain("**/XCUIElementTypeOther[`name == \"test-ADD TO CART\"`]"));
                if (pName.equals(productName)) {
                    button.click();
                    return true;
                }
            }
        } catch (Exception e) {
            return false;
        }
        return false;
    }

    public boolean selectProductByName(String productName) {
        for (int i = 0; i < productNames.size(); i++) {
            String itemNameLowerCase = getText(productNames.get(i)).toLowerCase();
            if (itemNameLowerCase.equals(productName.toLowerCase())) {
                return click(productItems.get(i));
            }
        }
        return false;
    }

    public String getProductPriceByName(String productName) {
        String productNameFromApp, productPriceFromApp;
        for (WebElement item : productItems) {
            if (isIOS()) {
                productNameFromApp = item.findElement(AppiumBy.iOSClassChain("**/XCUIElementTypeStaticText[`name == \"test-Item title\"`]")).getText();
                productPriceFromApp = item.findElement(AppiumBy.iOSClassChain("**/XCUIElementTypeStaticText[`name == \"test-Price\"`]")).getText();
            } else {
                productNameFromApp = item.findElement(AppiumBy.accessibilityId("store item text")).getText();
                productPriceFromApp = item.findElement(AppiumBy.accessibilityId("store item price")).getText();
            }
            if (productNameFromApp.equals(productName)) {
                return productPriceFromApp.replace("$", "");
            }
        }
        return "";
    }

    public boolean clickOnSelectedProductsPageItem(String productName) {
        return Utils.clickOnSelectedProductFromProductsList(driver, productName, 6);
    }

    public List<Double> getAllProductPrices() {
        return Utils.getAllProductsPrices(driver);
    }

    public List<String> getAllProductNames() {
        return Utils.getAllProductsNames(driver);
    }

    public boolean doProductsAction(String action) {
        if (action.equalsIgnoreCase("add")) {
            return click(addToCrtButtons.getFirst());
        } else {
            return click(removeButtons.getFirst());
        }
    }

    public boolean isFirstAddToCartButtonDisplayed() {
        return isDisplayed(addToCartButton);
    }
}
