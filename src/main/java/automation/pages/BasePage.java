package automation.pages;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.ios.IOSDriver;
import io.appium.java_client.pagefactory.AppiumFieldDecorator;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.openqa.selenium.*;
import org.openqa.selenium.interactions.PointerInput;
import org.openqa.selenium.interactions.Sequence;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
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
        if (driver instanceof AndroidDriver) {
            return true;
        }
        String platform = driver.getCapabilities().getPlatformName().toString();
        return platform.equalsIgnoreCase("android");
    }

    public boolean isIOS() {
        if (driver instanceof IOSDriver) {
            return true;
        }
        String platform = driver.getCapabilities().getPlatformName().toString();
        return platform.equalsIgnoreCase("ios");
    }

    protected boolean click(WebElement element) {
        try {
            wait.until(ExpectedConditions.elementToBeClickable(element)).click();
            return true;
        } catch (Exception e) {
            log.error("Element not visible: {}", e.getMessage());
            return false;
        }
    }

    protected String getText(WebElement element) {
        try {
            return wait.until(ExpectedConditions.elementToBeClickable(element)).getText();
        } catch (Exception e) {
            log.error("Element not visible:{} ", e.getMessage());
            return "";
        }
    }

    protected boolean enterDetails(WebElement element, String text) {
        try {
            wait.until(ExpectedConditions.elementToBeClickable(element));
            element.clear();
            element.sendKeys(text);
            return true;
        } catch (Exception e) {
            log.error("Element not visible: {}", e.getMessage());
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

    protected boolean scrollToElement(WebElement element, String elementText) {
        int maxScrollAttempts = 6;

        if (isAndroid()) {
            try {
                driver.findElement(AppiumBy.androidUIAutomator(
                        "new UiScrollable(new UiSelector().scrollable(true))" +
                                ".scrollIntoView(new UiSelector().text(\"" + elementText + "\"))"));
                return element.isDisplayed();
            } catch (Exception e) {
                log.warn("Native Android scroll failed, falling back to safe step-by-step scroll");
            }
        }

        for (int i = 0; i < maxScrollAttempts; i++) {
            try {
                if (element.isDisplayed()) {
                    log.info("Element found and displayed after {} scrolls.", i);
                    return true;
                }
            } catch (Exception e) {
                // האלמנט עדיין לא נולד ב-DOM, נמשיך לגלול בלי להתרסק
            }

            log.info("Element not visible yet, performing scroll attempt #{}", (i + 1));

            if (isIOS()) {
                try {
                    Map<String, Object> args = new HashMap<>();
                    args.put("direction", "down");
                    driver.executeScript("mobile: scroll", args);
                } catch (Exception e) {
                    executeW3CScroll();
                }
            } else {
                executeW3CScroll();
            }

            delayForMobileDomRefresh();
        }

        return false;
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
        try {
            return wait.until(ExpectedConditions.visibilityOf(element)).isDisplayed();
        } catch (Exception e) {
            log.error("Element not visible: {}", e.getMessage());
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

    public boolean clickOnStaleElement(By locator) throws InterruptedException {
        int retry = 3;
        for (int index = 0; index <= retry; index++) {
            try {
                driver.findElement(locator).click();
                return true;
            } catch (StaleElementReferenceException | NoSuchElementException e) {
                if (index == retry) {
                    return false;
                }
                Thread.sleep(500);
            }
        }
        return false;
    }
}