package automation.di;

import automation.drivers.DriverManager;
import automation.utils.ConfigurationsUtils;
import com.google.inject.Provider;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.ios.IOSDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import io.appium.java_client.ios.options.XCUITestOptions;

import java.net.ServerSocket;
import java.io.IOException;
import java.net.URL;
import java.time.Duration;

public class AppiumDriverProvider implements Provider<AppiumDriver> {

    private static final String APPIUM_URL = "http://127.0.0.1:4723/";

    // נתיבים מדויקים לאפליקציית SwagLabs בשתי הפלטפורמות
    private static final String ANDROID_SWAGLABS_APK = System.getProperty("user.dir") + "/src/test/resources/apps/Android.SauceLabs.Mobile.Sample.app.2.7.1.apk";
    private static final String IOS_APP_PATH = System.getProperty("user.dir") + "/src/test/resources/apps/iOS.Simulator.SauceLabs.Mobile.Sample.app.2.7.1.app";

    @Override
    public AppiumDriver get() {
        // הגנה: אם הטרד הזה כבר מחזיק דרייבר פעיל, נשתמש בו
        if (DriverManager.getDriver() != null) {
            return DriverManager.getDriver();
        }

        String platform = System.getProperty("platform");

        if (platform == null) {
            // קריאה מקובץ ה-global.properties שלך שבו הגדרת platform=ios
            platform = ConfigurationsUtils.readGlobalProperty("platform");
        }

        if (platform == null) {
            platform = "android";
        }

        platform = platform.toLowerCase().trim();

        try {
            String udid = DriverManager.getUdid();
            AppiumDriver driver;

            if (platform.equalsIgnoreCase("ios")) {
                // מנגנון הגנה: אם השתרבב UDID של אנדרואיד בטעות לתוך הטרד, ננקה אותו
                if (udid == null || udid.contains("emulator") || udid.contains("5554")) {
                    udid = null;
                }

                // קונפיגורציית ה-iOS המותאמת בול ל-SDK הזמין אצלך ב-Xcode
                XCUITestOptions options = new XCUITestOptions()
                        .setPlatformName("iOS")
                        .setAutomationName("XCUITest")
                        .setDeviceName("iPhone 15")
                        .setPlatformVersion("26.5")   // <--- תוקן לגרסה שה-simctl שלך דורש!
                        .setApp(IOS_APP_PATH)
                        .setWdaLocalPort(8100)
                        .setClearSystemFiles(true)
                        .setNoReset(true)
                        .setFullReset(false);

                options.setCapability("appium:waitForIdleTimeout", 3);
                options.setCapability("appium:shouldCheckForDOMUpdate", false);
                // הזרקת ה-UDID של אפל רק במידה והוא קיים ואינו null
                if (udid != null) {
                    options.setUdid(udid);
                }

                driver = new IOSDriver(new URL(APPIUM_URL), options);
            } else {
                // מנגנון הגנה לאנדרואיד: אם ה-UDID ריק או מכיל מקפים של אפל, נחזיר לפולבק
                if (udid == null || udid.contains("-")) {
                    udid = "emulator-5554";
                }

                // מנגנון מציאת פורט דינמי למניעת התנגשויות
                int dynamicSystemPort;
                try (ServerSocket socket = new ServerSocket(0)) {
                    dynamicSystemPort = socket.getLocalPort();
                } catch (IOException e) {
                    String xmlSystemPort = DriverManager.getSystemPort();
                    dynamicSystemPort = (xmlSystemPort != null) ? Integer.parseInt(xmlSystemPort) : 8200;
                }

                UiAutomator2Options options = new UiAutomator2Options()
                        .setPlatformName("Android")
                        .setAutomationName("UiAutomator2")
                        .setUdid(udid)
                        .setSystemPort(dynamicSystemPort)
                        .setApp(ANDROID_SWAGLABS_APK)
                        .setAppPackage("com.swaglabsmobileapp")
                        .setAppActivity(".MainActivity")
                        .setAutoGrantPermissions(true)
                        .setNoReset(false)
                        .setFullReset(false);

                options.setCapability("appium:forceAppLaunch", true);
                options.setCapability("appium:shouldTerminateApp", true);


                driver = new AndroidDriver(new URL(APPIUM_URL), options);
            }

            driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));

            // רישום הדרייבר בתוך ה-DriverManager
            DriverManager.setDriver(driver);
            return driver;

        } catch (Exception e) {
            throw new RuntimeException("CRITICAL: Failed to initialize AppiumDriver for platform: " + platform, e);
        }
    }
}