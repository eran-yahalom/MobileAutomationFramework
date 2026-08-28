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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static automation.utils.Utils.scrollDownALittle;

@Log4j2
public class CheckOutOverViewPage extends BasePage {

    @iOSXCUITFindBy(accessibility = "test-CANCEL")
    @AndroidFindBy(accessibility = "test-CANCEL")
    private WebElement cancelButton;

    @iOSXCUITFindBy(accessibility = "test-FINISH")
    @AndroidFindBy(accessibility = "test-FINISH")
    private WebElement finishButton;

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeStaticText[`label CONTAINS 'Item total'`]") // iOS Class Chain
    @AndroidFindBy(xpath = "//android.widget.TextView[contains(@text, 'Item total')]")
    private WebElement itemTotalValue;

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeStaticText[`label CONTAINS 'Tax'`]") // iOS Class Chain
    @AndroidFindBy(xpath = "//android.widget.TextView[contains(@text, 'Tax')]")
    private WebElement totalTaxValue;

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeStaticText[`name CONTAINS 'Total:'`]") // iOS Class Chain
    @AndroidFindBy(xpath = "//android.widget.TextView[starts-with(@text, 'Total')]")
    private WebElement totalPriceValue;

    @iOSXCUITFindBy(xpath = "//XCUIElementTypeOther[@name='test-Item']//XCUIElementTypeStaticText[@name='test-Amount']")
    // iOS XPath
    @AndroidFindBy(xpath = "//android.view.ViewGroup[@content-desc=\"test-Price\"]")
    private List<WebElement> prices;

    @iOSXCUITFindBy(xpath = "//XCUIElementTypeStaticText[contains(@name, 'Shipping Information')]/following::XCUIElementTypeStaticText[1]")
    @AndroidFindBy(xpath = "//android.widget.TextView[@text='Payment Information:']/following-sibling::android.widget.TextView")
    private List<WebElement> information;

    @iOSXCUITFindBy(iOSClassChain = "**/XCUIElementTypeStaticText[`name CONTAINS 'Payment'`]")
    @AndroidFindBy(xpath = "//android.widget.TextView[contains(@text, 'SauceCard')]")
    private WebElement creditCardNumber;

    @Inject
    public CheckOutOverViewPage(AppiumDriver driver) {
        super(driver);
    }

    public boolean clickOnCancelButton() {
        return click(cancelButton);
    }

    public boolean clickOnFinishButton() {
        scrollToText("FINISH");
        return click(finishButton);
    }

//    public double getTotalCartPriceWithScroll() {
//        // מפה למניעת כפילויות בגלילה: [מזהה שורה ייחודי -> (כמות * מחיר)]
//        Map<String, Double> productSubtotalsMap = new HashMap<>();
//
//        By itemRowLocator = AppiumBy.accessibilityId("test-Item");
//        By footerLocator = AppiumBy.xpath("//android.widget.TextView[contains(@text, 'Sauce Labs. All Rights Reserved.')]");
//
//        for (int i = 0; i < 10; i++) {
//            // 1. מוצאים את כל שורות המוצרים שקיימות כרגע במסך
//            List<WebElement> productRows = driver.findElements(itemRowLocator);
//
//            for (WebElement row : productRows) {
//                try {
//                    String rowId = ((org.openqa.selenium.remote.RemoteWebElement) row).getId();
//
//                    // 2. שימוש ב-XPath יחסי מתוך השורה (הנקודה . בתחילת ה-XPath קריטית!)
//                    String qtyText = row.findElement(By.xpath(".//android.view.ViewGroup[@content-desc='test-Amount']/android.widget.TextView")).getText().trim();
//                    int qty = qtyText.isEmpty() ? 1 : Integer.parseInt(qtyText);
//
//                    String priceText = row.findElement(By.xpath(".//android.view.ViewGroup[@content-desc='test-Price']/android.widget.TextView")).getText().replaceAll("[^0-9.]", "");
//                    double price = Double.parseDouble(priceText);
//
//                    // 3. חישוב המכפלה למוצר הספציפי והכנסה למפה
//                    productSubtotalsMap.put(rowId, qty * price);
//
//                } catch (Exception ignored) {
//                    // הגנה מאלמנטים שחתוכים במסך בזמן גלילה
//                }
//            }
//
//            // תנאי עצירה: הגענו לסוף העמוד
//            if (!driver.findElements(footerLocator).isEmpty() && driver.findElement(footerLocator).isDisplayed()) {
//                break;
//            }
//
//            Utils.scrollDownALittle(driver);
//            Utils.delayForMobileDomRefresh();
//        }
//
//        // 4. סכימה של כל ה-Subtotals מתוך המפה
//        double totalSum = productSubtotalsMap.values().stream().mapToDouble(Double::doubleValue).sum();
//        log.info("Calculated total cart price: ${}", totalSum);
//        return java.math.BigDecimal.valueOf(totalSum)
//                .setScale(2, java.math.RoundingMode.HALF_UP)
//                .doubleValue();
//    }

    public double getTotalCartPriceWithScroll() {
        // מפה למניעת כפילויות בגלילה: [מזהה שורה ייחודי -> (כמות * מחיר)]
        Map<String, Double> productSubtotalsMap = new HashMap<>();

        // 1. זיהוי דינמי של הפלטפורמה הנוכחית בזמן ריצה
        boolean isIOS = driver instanceof io.appium.java_client.ios.IOSDriver;

        // 2. הגדרת לוקייטור האב (השורה הכללית של הפריט) בהתאם למערכת ההפעלה
        By itemRowLocator = AppiumBy.accessibilityId("test-Item");

        // 3. הגדרת לוקייטורים פנימיים יחסיים (הנקודה . בתחילת ה-XPath קריטית!)
        String qtyXpath = isIOS ? "//XCUIElementTypeOther[@name=\"test-Amount\"]/XCUIElementTypeStaticText"
                : ".//android.view.ViewGroup[@content-desc='test-Amount']/android.widget.TextView";

        String priceXpath = isIOS ? "//XCUIElementTypeOther[@name=\"test-Price\"]/XCUIElementTypeStaticText"
                : ".//android.view.ViewGroup[@content-desc='test-Price']/android.widget.TextView";

        // 4. הגדרת תנאי עצירת גלילה (הפוטר בתחתית המסך)
        By footerLocator = isIOS ? AppiumBy.iOSClassChain("**/XCUIElementTypeStaticText[`name CONTAINS 'All Rights Reserved'`]")
                : AppiumBy.xpath("//android.widget.TextView[contains(@text, 'Sauce Labs. All Rights Reserved.')]");

        // לולאת גלילה מוגבלת (עד 10 גלילות) למניעת לולאה אינסופית
        for (int i = 0; i < 10; i++) {

            // שליפת כל שורות המוצרים שגלויות כרגע על המסך
            List<WebElement> productRows = driver.findElements(itemRowLocator);

            for (WebElement row : productRows) {
                try {
                    // חילוץ ה-ID הייחודי של האלמנט כדי למנוע ספירה כפולה של אותו מוצר בגלילה
                    String rowId = ((org.openqa.selenium.remote.RemoteWebElement) row).getId();

                    // חילוץ כמות הפריטים (Quantity)
                    String qtyText = row.findElement(By.xpath(qtyXpath)).getText().trim();
                    int qty = qtyText.isEmpty() ? 1 : Integer.parseInt(qtyText);

                    // חילוץ המחיר וניקוי סימני מטבע ($) או רווחים
                    String priceText = row.findElement(By.xpath(priceXpath)).getText().replaceAll("[^0-9.]", "");
                    double price = Double.parseDouble(priceText);

                    // הכנסה למפה - אם ה-rowId כבר קיים, הוא פשוט יידרס ולא ייספר פעמיים
                    productSubtotalsMap.put(rowId, qty * price);

                } catch (Exception ignored) {
                    // הגנה מפני אלמנטים שחתוכים במסך או משתנים תוך כדי תנועת הגלילה
                }
            }

            // 5. מנגנון עצירה חכם: בדיקה האם הגענו לסוף העמוד והפוטר מוצג
            try {
                List<WebElement> footers = driver.findElements(footerLocator);
                if (!footers.isEmpty() && footers.get(0).isDisplayed()) {
                    log.info("Footer detected. Reached the end of the page.");
                    break;
                }
            } catch (Exception e) {
                // הגנה במקרה שהבדיקה הנייטיבית נכשלת בזמן ריענון המסך
            }

            // ביצוע גלילה קלה מטה והמתנה קצרה להתייצבות ה-DOM
            Utils.scrollDownALittle(driver);
            Utils.delayForMobileDomRefresh();
        }

        // 6. סכימה של כל ה-Subtotals שנאספו במפה הכללית
        double totalSum = productSubtotalsMap.values().stream().mapToDouble(Double::doubleValue).sum();
        log.info("Calculated total cart price across all items: ${}", totalSum);

        // החזרת הערך עם עיגול מדויק של 2 ספרות לאחר הנקודה
        return java.math.BigDecimal.valueOf(totalSum)
                .setScale(2, java.math.RoundingMode.HALF_UP)
                .doubleValue();
    }

    public String getItemTotal() {
        return itemTotalValue.getText().replaceAll("[^0-9.]", "");
    }

    public String getTax() {
        return totalTaxValue.getText().replaceAll("[^0-9.]", "");
    }

    public String getTotalPrice() {
        return getText(totalPriceValue).replaceAll("[^0-9.]", "");
    }

    public Double getTotalPriceWithTax() {
        Double itemsTotal = Double.valueOf(getItemTotal());
        Double tax = Double.valueOf(getTax());
        return itemsTotal + tax;
    }
}
