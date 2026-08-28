package automation.pages;

import automation.utils.Utils;
import com.google.inject.Inject;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.pagefactory.AndroidFindBy;
import io.appium.java_client.pagefactory.iOSXCUITFindBy;
import lombok.extern.log4j.Log4j2;
import org.openqa.selenium.WebElement;

import java.util.List;

@Log4j2
public class TogglePage extends BasePage {

    @AndroidFindBy(uiAutomator = "new UiSelector().description(\"test-Item\")")
    private List<WebElement> items;

    @AndroidFindBy(xpath = "//android.widget.ScrollView[@content-desc='test-PRODUCTS']//android.widget.TextView[@content-desc='test-Price']")
    private List<WebElement> prices;

    @iOSXCUITFindBy(xpath = "//XCUIElementTypeOther[@label='+' and not(*)]")
    @AndroidFindBy(uiAutomator = "new UiSelector().text(\"+\")")
    private List<WebElement> plusIcons;

    @AndroidFindBy(uiAutomator = "new UiSelector().text(\"\uDB80\uDDDB\")")
    private List<WebElement> dragAndDropIcons;

    @AndroidFindBy(accessibility = "test-Item title")
    private List<WebElement> productsNames;

    @Inject
    public TogglePage(AppiumDriver driver) {
        super(driver);
    }


//    public boolean clickOnAddProductToCart(String productName,int buttonPosition) {
//        for (int i = 0; i < 6; i++) {
//            try {
//                // XPath דינמי: מוצא את ה-ViewGroup שמכיל את שם המוצר המבוקש,
//                // וצולל בתוכו ישירות ל-ViewGroup של כפתור הפלוס/עגלה
//                String xpathExpression = String.format(
//                        "//android.view.ViewGroup[@content-desc='test-Item' and .//android.widget.TextView[@text='%s']]" +
//                                "//android.view.ViewGroup[@content-desc='test-ADD TO CART' or @content-desc='test-Drag Handle']",
//                        productName
//                );
//
//                List<WebElement> targetButtons = driver.findElements(AppiumBy.xpath(xpathExpression));
//
//                // אם נמצא כפתור מתאים על המסך - נקליק עליו ונסיים ברווח
//                if (!targetButtons.isEmpty()) {
//                    targetButtons.get(buttonPosition).click();
//                    return true;
//                }
//            } catch (Exception e) {
//                // הגנה בזמן תנועה/גלילה
//            }
//
//            // אם המוצר לא נמצא במסך הנוכחי, נגלול קצת למטה וננסה שוב
//            Utils.scrollUpALittle(driver); // (שים לב: אם המתודה גוללת למטה, השם שלה תקין. אם היא גוללת למעלה, וודא שאתה קורא ל-scrollDown)
//
//            try {
//                Thread.sleep(500); // הפוגה קלה להתייצבות ה-DOM לאחר גלילה
//            } catch (InterruptedException e) {
//                Thread.currentThread().interrupt();
//            }
//        }
//        return false;
//    }


    public boolean clickOnAddToCartButtonFromProductsPage(String productName, int buttonPosition) {
        for (int i = 0; i < 6; i++) {
            try {
                List<WebElement> targetButtons;

                if (driver instanceof io.appium.java_client.ios.IOSDriver) {
                    // Class Chain דינמי ל-iOS:
                    // 1. מוצא קונטיינר מסוג test-Item שיש בתוכו StaticText עם שם המוצר
                    // 2. צולל בתוכו ישירות לכל אלמנט שהשם שלו מכיל ADD TO CART
                    String xpathExpression = String.format(
                            "//XCUIElementTypeOther[@name='test-Item' and contains(@label, '%s')]//XCUIElementTypeOther[contains(@label, 'ADD TO CART')]",
                            productName
                    );

                    targetButtons = driver.findElements(AppiumBy.xpath(xpathExpression));
                } else {
                    // אנדרואיד המקורי שלך
                    String xpathExpression = String.format(
                            "//android.view.ViewGroup[@content-desc='test-Item' and .//android.widget.TextView[@text='%s']]" +
                                    "//android.view.ViewGroup[@content-desc='test-ADD TO CART' or @content-desc='test-Drag Handle']",
                            productName
                    );
                    targetButtons = driver.findElements(AppiumBy.xpath(xpathExpression));
                }

                // אם נמצא כפתור מתאים על המסך - נקליק עליו ונסיים
                if (targetButtons != null && !targetButtons.isEmpty()) {
                    log.info("Found product '{}', clicking add to cart button...", productName);

                    if (driver instanceof io.appium.java_client.ios.IOSDriver) {
                        // ב-iOS שימוש ב-Native Tap באמצעות elementId תמיד יציב ומדויק יותר בלחיצות בתוך רשימות
                        targetButtons.get(buttonPosition + 1).click();
                    } else {
                        targetButtons.get(buttonPosition).click();
                    }
                    return true;
                }
            } catch (Exception e) {
                log.warn("Attempt {} to find product '{}' failed, trying to scroll... Error: {}", i + 1, productName, e.getMessage());
            }

            // גלילה להתקדמות אם לא נמצא על המסך
            Utils.scrollUpALittle(driver);

            try {
                Thread.sleep(500); // הפוגה קלה להתייצבות ה-DOM
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        log.error("Could not find product '{}' after scrolling", productName);
        return false;
    }

    public boolean clickOnProductPlusButtonFromTogglePage(String productName, int buttonPosition) {
        for (int i = 0; i < 6; i++) {
            try {
                List<WebElement> targetButtons;

                if (driver instanceof io.appium.java_client.ios.IOSDriver) {
                    // Class Chain דינמי ל-iOS:
                    // 1. מוצא קונטיינר מסוג test-Item שיש בתוכו StaticText עם שם המוצר
                    // 2. צולל בתוכו ישירות לכל אלמנט שהשם שלו מכיל ADD TO CART
                    String xpathExpression = String.format(
                            "//XCUIElementTypeOther[@name='test-Item' and contains(@label, '%s')]//XCUIElementTypeOther[contains(@label, '+') or contains(@label, '-')]",
                            productName
                    );

                    targetButtons = driver.findElements(AppiumBy.xpath(xpathExpression));
                } else {
                    // אנדרואיד המקורי שלך
                    String xpathExpression = String.format(
                            "//android.view.ViewGroup[@content-desc='test-Item' and .//android.widget.TextView[@text='%s']]" +
                                    "//android.view.ViewGroup[@content-desc='test-ADD TO CART' or @content-desc='test-Drag Handle']",
                            productName
                    );
                    targetButtons = driver.findElements(AppiumBy.xpath(xpathExpression));
                }

                // אם נמצא כפתור מתאים על המסך - נקליק עליו ונסיים
                if (targetButtons != null && !targetButtons.isEmpty()) {
                    log.info("Found product '{}', clicking add to cart button...", productName);

                    if (driver instanceof io.appium.java_client.ios.IOSDriver) {
                        // ב-iOS שימוש ב-Native Tap באמצעות elementId תמיד יציב ומדויק יותר בלחיצות בתוך רשימות
                        targetButtons.get(buttonPosition + 4).click();
                    } else {
                        targetButtons.get(buttonPosition).click();
                    }
                    return true;
                }
            } catch (Exception e) {
                log.warn("Attempt {} to find product '{}' failed, trying to scroll... Error: {}", i + 1, productName, e.getMessage());
            }

            // גלילה להתקדמות אם לא נמצא על המסך
            Utils.scrollUpALittle(driver);

            try {
                Thread.sleep(500); // הפוגה קלה להתייצבות ה-DOM
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        log.error("Could not find product '{}' after scrolling", productName);
        return false;
    }


    public boolean clickOnRemoveProductFromCart(String productName) {
        for (int i = 0; i < 6; i++) {
            try {
                // XPath דינמי: מוצא את הכרטיס עם שם המוצר המבוקש,
                // וצולל פנימה רק ל-ViewGroup שמכיל טקסט של מינוס (-)
                String xpathExpression = String.format(
                        "//android.view.ViewGroup[@content-desc='test-Item' and .//android.widget.TextView[@text='%s']]" +
                                "//android.view.ViewGroup[.//android.widget.TextView[@text='-']]",
                        productName
                );

                List<WebElement> removeButtons = driver.findElements(AppiumBy.xpath(xpathExpression));

                // אם נמצא כפתור מינוס מתאים על המסך - נקליק עליו כדי להסיר
                if (!removeButtons.isEmpty()) {
                    removeButtons.getFirst().click();
                    return true;
                }
            } catch (Exception e) {
                // הגנה מפני שינויים דינמיים ב-DOM בזמן תנועה
            }

            // אם המוצר לא נמצא במסך הנוכחי, נגלול כדי לחפש אותו בשאר הקטלוג
            Utils.scrollUpALittle(driver);

            try {
                Thread.sleep(500); // התייצבות קלה של המסך
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        return false;
    }

    public boolean isFirstPlusButtonDisplayed() {
        if (isIOS()) {
            return !plusIcons.isEmpty();
        } else {
            return isDisplayed(dragAndDropIcons.getFirst());
        }
    }
}
