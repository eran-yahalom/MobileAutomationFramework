package automation.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.ios.IOSDriver;
import io.appium.java_client.pagefactory.AppiumFieldDecorator;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.openqa.selenium.*;
import org.openqa.selenium.interactions.Pause;
import org.openqa.selenium.interactions.PointerInput;
import org.openqa.selenium.interactions.Sequence;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import javax.swing.text.Element;
import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.*;
import java.util.NoSuchElementException;

@Slf4j
public abstract class BasePage {
    protected AppiumDriver driver;
    protected WebDriverWait wait;

    public BasePage(AppiumDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        PageFactory.initElements(new AppiumFieldDecorator(driver), this);
    }

    public boolean isAndroid() {
        if (driver == null) {
            return false;
        }
        if (driver instanceof AndroidDriver) {
            return true;
        }
        Capabilities caps = driver.getCapabilities();
        Object platform = caps != null ? caps.getPlatformName() : null;
        return platform != null && "android".equalsIgnoreCase(platform.toString());
    }

    public boolean isIOS() {
        if (driver instanceof IOSDriver) {
            return true;
        }
        String platform = driver.getCapabilities().getPlatformName().toString();
        return platform.equalsIgnoreCase("ios");
    }

    public boolean click(WebElement element) {
        if (element == null) {
            log.warn("Element is null");
            return false;
        }
        try {
            WebElement button = wait.until(ExpectedConditions.elementToBeClickable(element));
            button.click();
            return true;
        } catch (NoSuchElementException | TimeoutException | StaleElementReferenceException e) {
            log.error("Cant click on element");
            return false;
        }
    }

    public String getText(WebElement element) {
        if (element == null) {
            log.warn("Element is null");
            return "";
        }
        try {
            WebElement e = wait.until(ExpectedConditions.visibilityOf(element));
            return e.getText();

        } catch (NoSuchElementException | TimeoutException | StaleElementReferenceException e) {
            log.error("Cant get element text", e);
            return "";
        }
    }

    public boolean enterDetails(WebElement element, String text) {
        if (element == null || text == null) {
            log.warn("Text or element is null");
            return false;
        }
        try {
            WebElement field = wait.until(ExpectedConditions.elementToBeClickable(element));
            field.clear();
            field.sendKeys(text);
            return true;
        } catch (TimeoutException | StaleElementReferenceException | NoSuchElementException e) {
            log.error("cant fill text field", e);
            return false;
        }
    }

    public boolean scrollToText(String text) {
        if (driver instanceof io.appium.java_client.ios.IOSDriver) {
            try {
                log.info("Attempting to scroll directly to text: '{}' on iOS", text);

                Map<String, Object> args = new HashMap<>();
                // NSPredicate string לחיפוש האלמנט
                args.put("predicateString", "label == '" + text + "' OR value == '" + text + "' OR name == '" + text + "'");
                args.put("direction", "down");

                driver.executeScript("mobile: scroll", args);
                log.info("Successfully scrolled to iOS text: {}", text);
                return true;
            } catch (Exception e) {
                log.warn("iOS scroll finished or failed for text '{}': {}", text, e.getMessage());
                return false;
            }

        } else if (driver instanceof io.appium.java_client.android.AndroidDriver) {
            try {
                log.info("Attempting to scroll to text: '{}' on Android", text);
                driver.findElement(AppiumBy.androidUIAutomator(
                        "new UiScrollable(new UiSelector().scrollable(true))" +
                                ".scrollIntoView(new UiSelector().text(\"" + text + "\"))"));
                log.info("Android UiScrollable successfully located text: {}", text);
                return true;
            } catch (Exception e) {
                log.error("Android failed to scroll to text: {}. Error: {}", text, e.getMessage());
                return false;
            }
        }

        log.error("Driver is neither AndroidDriver nor IOSDriver");
        return false;
    }

    protected boolean scrollToElement(WebElement element, String direction) {
        final int maxScrollAttempts = 6;
        if (element == null) {
            return false;
        }

        String dir = (direction == null || direction.isBlank()) ? "DOWN" : direction.trim().toUpperCase();

        for (int i = 0; i < maxScrollAttempts; i++) {
            if (isElementDisplayedSafely(element)) {
                if (i > 0) {
                    log.info("Element found and displayed after {} scrolls ({}).", i, dir);
                }
                return true;
            }

            log.info("Element not visible yet, performing scroll attempt #{} ({})", (i + 1), dir);

            if (isIOS()) {
                try {
                    Map<String, Object> args = new HashMap<>();
                    args.put("direction", "UP".equals(dir) ? "up" : "down");
                    driver.executeScript("mobile: scroll", args);
                } catch (Exception e) {
                    executeW3CScroll(dir);
                }
            } else {
                executeW3CScroll(dir);
            }

            delayForMobileDomRefresh();
        }

        return isElementDisplayedSafely(element);
    }

    private boolean isElementDisplayedSafely(WebElement element) {
        if (element == null) {
            return false;
        }
        try {
            return element.isDisplayed();
        } catch (StaleElementReferenceException | NoSuchElementException e) {
            return false;
        }
    }

    protected void executeW3CScroll(String direction) {
        String dir = (direction == null || direction.isBlank()) ? "DOWN" : direction.trim().toUpperCase();
        Dimension size = driver.manage().window().getSize();
        int centerX = size.width / 2;

        int startY = "UP".equals(dir) ? (int) (size.height * 0.30) : (int) (size.height * 0.75);
        int endY = "UP".equals(dir) ? (int) (size.height * 0.75) : (int) (size.height * 0.30);

        PointerInput finger = new PointerInput(PointerInput.Kind.TOUCH, "finger");
        Sequence swipe = new Sequence(finger, 1)
                .addAction(finger.createPointerMove(Duration.ZERO, PointerInput.Origin.viewport(), centerX, startY))
                .addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()))
                .addAction(new Pause(finger, Duration.ofMillis(150)))
                .addAction(finger.createPointerMove(Duration.ofMillis(450), PointerInput.Origin.viewport(), centerX, endY))
                .addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()));

        try {
            driver.perform(List.of(swipe));
        } catch (Exception e) {
            log.warn("W3C scroll ({}) failed: {}", dir, e.getMessage());
        }
    }

    public void scrollDown() {
        String platform = System.getProperty("platform", "android");

        if (platform.equalsIgnoreCase("ios")) {
            try {
                Map<String, Object> args = new HashMap<>();
                args.put("direction", "down");
                driver.executeScript("mobile: scroll", args);
            } catch (Exception e) {
                log.error("Failed executing iOS mobile:scroll, falling back to W3C actions");
                executeW3CScroll();
            }
        } else {
            executeW3CScroll();
        }
    }

    private void executeW3CScroll() {
        int height = driver.manage().window().getSize().getHeight();
        int width = driver.manage().window().getSize().getWidth();
        PointerInput finger = new PointerInput(PointerInput.Kind.TOUCH, "finger");
        Sequence scroll = new Sequence(finger, 1);
        scroll.addAction(finger.createPointerMove(Duration.ZERO, PointerInput.Origin.viewport(), width / 2, (int) (height * 0.8)));
        scroll.addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()));
        scroll.addAction(finger.createPointerMove(Duration.ofMillis(600), PointerInput.Origin.viewport(), width / 2, (int) (height * 0.2)));
        scroll.addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()));
        driver.perform(Collections.singletonList(scroll));
    }

    public void takeScreenshot(String fileName) {
        File file = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
        try {
            FileUtils.copyFile(file, new File("target/screenshots/" + fileName + ".png"));
        } catch (IOException e) {
            log.error("Failed to save screenshot: {}", e.getMessage());
        }
    }

    public boolean goBack() {
        try {
            driver.navigate().back();
            return true;
        } catch (Exception e) {
            log.error("Failed to navigate back: {}", e.getMessage());
            return false;
        }
    }

    public boolean isEnabled(WebElement element) {
        try {
            return wait.until(ExpectedConditions.visibilityOf(element)).isEnabled();
        } catch (Exception e) {
            log.error("Element not visible: {}", e.getMessage());
            return false;
        }
    }

    public boolean isDisplayed(WebElement element) {
        if (element == null) {
            log.warn("Element is null");
            return false;
        }
        try {
            WebElement e = wait.until(ExpectedConditions.visibilityOf(element));
            return e.isDisplayed();
        } catch (TimeoutException | StaleElementReferenceException | NoSuchElementException e) {
            log.error("Cant get element", e);
            return false;
        }
    }

    protected void delayForMobileDomRefresh() {
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.info("Thread sleep was interrupted: {}", e.getMessage());
        }
    }

    public void waitForSeconds(int seconds) {
        try {
            java.util.concurrent.TimeUnit.SECONDS.sleep(seconds);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Wait was interrupted: {}", e.getMessage());
        }
    }

    public boolean clickOnStaleElement(By locator) {
        int retry = 3;
        for (int index = 1; index <= retry; index++) {
            try {
                WebElement e = wait.until(ExpectedConditions.elementToBeClickable(locator));
                e.click();
                return true;

            } catch (StaleElementReferenceException | NoSuchElementException e) {
                log.warn("Cand find element {} try {}/{}", locator, index, retry, e);
            }
        }
        return false;
    }
}