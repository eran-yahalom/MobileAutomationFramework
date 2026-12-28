package automation.pages;

import automation.utils.Utils;
import com.google.inject.Inject;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;
import lombok.extern.log4j.Log4j2;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.PointerInput;
import org.openqa.selenium.interactions.Sequence;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.time.Duration;
import java.util.*;

@Log4j2
public class CartPage extends BasePage {

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeOther[`name == \"test-Item\"`][`index == 0`]")
    @AndroidFindBy(accessibility = "test-Item")
    private List<WebElement> productItems;

    @AndroidFindBy(accessibility = "product label")
    private List<WebElement> productLabels;

    @AndroidFindBy(accessibility = "total number")
    private WebElement totalNumberLabel;

    @AndroidFindBy(accessibility = "total price")
    private WebElement totalPriceLabel;

    @iOSXCUITFindBy(accessibility = "test-CHECKOUT")
    @AndroidFindBy(accessibility = "test-CHECKOUT")
    private WebElement checkOutButton;

    @AndroidFindBy(accessibility = "Go Shopping button")
    private WebElement goShoppingButton;

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeOther[`name == 'test-Item'`]/XCUIElementTypeOther[`index == 0`]")
    @AndroidFindBy(accessibility = "test-Amount")
    private List<WebElement> itemsNumber;

    @iOSXCUITFindBy(accessibility = "test-CONTINUE SHOPPING")
    @AndroidFindBy(accessibility = "test-CONTINUE SHOPPING")
    private WebElement continueShoppingButton;

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeOther[`name == 'test-Description'`]/XCUIElementTypeStaticText[`index == 0`]")
    @AndroidFindBy(xpath = "//android.view.ViewGroup[@content-desc=\"test-Description\"]/android.widget.TextView[1]")
    private List<WebElement> productsNames;

    @Inject
    public CartPage(AppiumDriver driver) {
        super(driver);
    }

    public boolean isProductInCart1(String targetName, int numberOfItems) {

        for (int i = 0; i < numberOfItems; i++) {
            List<WebElement> visibleRows = driver.findElements(AppiumBy.accessibilityId("product row"));
            if (visibleRows.isEmpty()) {
                return false;
            }

            WebElement currentRow = visibleRows.get(0);

            String currentHeader = currentRow.findElement(AppiumBy.accessibilityId("product label")).getText();

            if (currentHeader.equalsIgnoreCase(targetName)) {
                log.error("Found product: {}", currentHeader);
                return true;
            }

            if (i < numberOfItems - 1) {
                driver.findElement(AppiumBy.androidUIAutomator(
                        "new UiScrollable(new UiSelector().scrollable(true)).scrollForward(25)"
                ));

                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }

        log.info("Product {}'", targetName + "' was not found in cart.");
        return false;
    }

    private void scrollUP30PercentOfScreen() {
        PointerInput finger = new PointerInput(PointerInput.Kind.TOUCH, "finger");
        Sequence scroll = new Sequence(finger, 1);

        scroll.addAction(finger.createPointerMove(Duration.ZERO, PointerInput.Origin.viewport(), 500, 1200));
        scroll.addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()));

        scroll.addAction(finger.createPointerMove(Duration.ofMillis(600), PointerInput.Origin.viewport(), 500, 700));
        scroll.addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()));

        driver.perform(Collections.singletonList(scroll));
    }

    private void addVisibleItemsToSet(Set<String> set) {
        List<WebElement> rows = driver.findElements(AppiumBy.accessibilityId("product row"));
        for (WebElement row : rows) {
            try {
                String name = row.findElement(AppiumBy.accessibilityId("product label")).getText();
                set.add(name);
            } catch (Exception e) {
                log.info("Skipping an off-screen element");
            }
        }
    }

    public boolean removeAllProductsWithScroll() {
        log.info("Starting to remove all products from the cart...");
        boolean keepChecking = true;

        while (keepChecking) {
            List<WebElement> visibleRemoveButtons = driver.findElements(AppiumBy.accessibilityId("test-REMOVE"));

            while (!visibleRemoveButtons.isEmpty()) {
                try {
                    log.info("Removing an item from the cart...");
                    visibleRemoveButtons.get(0).click();
                    delayForMobileDomRefresh();
                } catch (Exception e) {
                    log.warn("Failed to click remove button, refreshing list. Message: {}", e.getMessage());
                }
                visibleRemoveButtons = driver.findElements(AppiumBy.accessibilityId("test-REMOVE"));
            }

            log.info("No more visible remove buttons, attempting to scroll down for hidden items...");
            boolean didScroll = scrollDownUIAutomator();

            if (!didScroll && driver.findElements(AppiumBy.accessibilityId("test-REMOVE")).isEmpty()) {
                log.info("Reached the bottom of the cart screen.");
                keepChecking = false;
            }
        }

        boolean isCartEmpty = driver.findElements(AppiumBy.accessibilityId("test-REMOVE")).isEmpty();
        log.info("All items removed successfully: {}", isCartEmpty);

        return isCartEmpty;
    }

    private boolean scrollDownUIAutomator() {
        try {
            String scrollCommand = "new UiScrollable(new UiSelector().scrollable(true)).scrollForward()";
            Object result = driver.executeScript("mobile: androiduiAutomator", Map.of("expression", scrollCommand));
            return result instanceof Boolean && (Boolean) result;
        } catch (Exception e) {
            return false;
        }
    }

    public int getTotalNumberOfItems() {
        try {
            String totalText = totalNumberLabel.getText();
            String numberOnly = totalText.replaceAll("[^0-9]", "");
            return Integer.parseInt(numberOnly);
        } catch (Exception e) {
            log.info("Failed to parse total number of items: {}", e.getMessage());
            return 0;
        }
    }

    public double getTotalPrice() {
        try {
            String priceText = totalPriceLabel.getText();
            String numberOnly = priceText.replaceAll("[^0-9.]", "");
            return Double.parseDouble(numberOnly);
        } catch (Exception e) {
            log.info("Failed to parse total price: {}", e.getMessage());
            return 0.0;
        }
    }

    public double sumAllPrices(List<WebElement> prices) {
        double sum = 0;
        try {
            if (prices == null || prices.isEmpty()) {
                return 0.0;
            }
            for (WebElement price : prices) {
                String p = price.getText().replaceAll("[^0-9.]", "");
                if (p.isBlank()) {
                    return 0.0;
                }
                sum += Double.parseDouble(p);
            }
        } catch (Exception e) {
            log.error("");
            return 0.0;
        }
        return sum;
    }

    public double getMaxPrice(List<WebElement> prices) {
        List<Double> sPrices = new ArrayList<>();
        try {

            if (prices == null || prices.isEmpty()) {
                return 0.0;
            }
            for (WebElement price : prices) {
                sPrices.add(Double.parseDouble(price.getText().replaceAll("[^0-9]", "")));
            }
            return Collections.max(sPrices);


        } catch (Exception e) {
            return 0.0;
        }
    }

    public boolean clickProceedToCheckout() {
        try {
//            wait.until(ExpectedConditions.visibilityOf(checkOutButton));
            scrollToText("CHECKOUT");
            return click(checkOutButton);
        } catch (Exception e) {
            log.info("Failed to click on Proceed To Checkout button: {}", e.getMessage());
            return false;
        }
    }

    public boolean isProductInCart(String productName) {
        return Utils.isRequestedProductInCart(driver, productsNames, productName);
    }

    public int countCartItemsWithExactScroll(int numberOfItems) {
        return Utils.countCartItemsWithExactScroll(driver, numberOfItems - 1);
    }

    public boolean increaseNumberOfItemsInCart(String productName, int numberOfItems, int currentItemsInCartCount) {
        return Utils.incOrDecNumberOfCartItems(driver, productName, currentItemsInCartCount, "inc", numberOfItems);
    }

    public boolean decreaseNumberOfItemsInCart(String productName, int numberOfItems, int currentItemsInCartCount) {
        return Utils.incOrDecNumberOfCartItems(driver, productName, currentItemsInCartCount, "dec", numberOfItems);
    }

    public boolean isGoShoppingButtonDisplayed() {
        return isDisplayed(goShoppingButton) && isEnabled(goShoppingButton);
    }

    public boolean clickGoShoppingButton() {
        try {
            return click(goShoppingButton);
        } catch (Exception e) {
            log.info("Failed to click on Go Shopping button: {}", e.getMessage());
            return false;
        }
    }

    public double calculateTotalCartPrice(int expectedTotalItems) {
        double totalCalculatedCartPrice = 0.0;

        Set<String> processedProducts = new HashSet<>();

        int maxScrolls = 7;

        for (int i = 0; i < expectedTotalItems; i++) {
            List<WebElement> currentVisibleRows = driver.findElements(
                    AppiumBy.xpath("//android.view.ViewGroup[@content-desc='product row']")
            );

            for (WebElement row : currentVisibleRows) {
                try {
                    String productName = row.findElement(AppiumBy.xpath(".//android.widget.TextView[@content-desc='product label']")).getText();

                    if (processedProducts.contains(productName)) {
                        continue;
                    }

                    String priceText = row.findElement(AppiumBy.xpath("//android.widget.TextView[@content-desc=\"product price\"]")).getText();
                    String quantityText = row.findElement(AppiumBy.xpath("//android.view.ViewGroup[@content-desc=\"counter amount\"]/android.widget.TextView")).getText();

                    double price = Double.parseDouble(priceText.replaceAll("[^0-9.]", ""));
                    int quantity = Integer.parseInt(quantityText.trim());

                    totalCalculatedCartPrice += (price * quantity);

                    processedProducts.add(productName);

                    log.info(String.format("Calculated: %s | Price: %.2f | Qty: %d", productName, price, quantity));

                } catch (Exception e) {
                    log.info("Skipping a partially visible row, will retry next scroll...");
                }
            }

            if (processedProducts.size() >= expectedTotalItems) {
                log.info("Successfully processed all " + expectedTotalItems + " items.");
                break;
            }

            log.info("Processed {}", processedProducts.size() + " items so far. Scrolling down...");
            Utils.scrollDown(driver);
            Utils.delayForMobileDomRefresh();
        }

        return totalCalculatedCartPrice;
    }

    public int countNumberOfProductElementsInCart() {
        try {
            return productItems.size();
        } catch (Exception e) {
            log.error("Cant count number of products in cart");
            return 0;
        }
    }

    public int countAllCartProductsCount() {
        return Utils.sumAllProductQuantitiesWithScroll(driver);
    }

    public boolean clickOnContinueShoppingButton() {
        return click(continueShoppingButton);
    }

    private static final By IOS_ITEM_TITLE = AppiumBy.xpath(
            "//XCUIElementTypeStaticText[contains(@name,\"Sauce Labs\")]");

    private static final By IOS_ITEM_PRICE = AppiumBy.xpath(
            "//XCUIElementTypeStaticText[contains(@name,\"$\")]");

    public String getProductPriceByName(String productName) {
        String productNameFromApp, productPriceFromApp;
        for (WebElement item : productItems) {
            if (isIOS()) {
                productNameFromApp = item.findElements(IOS_ITEM_TITLE).getLast().getText();
                productPriceFromApp = item.findElement(IOS_ITEM_PRICE).getText();
            } else {
                productNameFromApp = item.findElement(AppiumBy.xpath("//android.widget.TextView[contains(@text,\"$\")]")).getText();
                productPriceFromApp = item.findElement(AppiumBy.xpath("//android.widget.TextView[contains(@text,\"Sauce Labs\")]")).getText();
            }
            if (productNameFromApp.equals(productName)) {
                return productPriceFromApp.replace("$", "");
            }
        }
        return "";
    }
}
