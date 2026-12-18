package automation.di;

import automation.drivers.DriverManager;
import automation.utils.ConfigurationsUtils;
import com.google.inject.Provider;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import io.appium.java_client.ios.IOSDriver;
import io.appium.java_client.ios.options.XCUITestOptions;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.URL;
import java.time.Duration;

public class AppiumDriverProvider implements Provider<AppiumDriver> {

    private static final String APPIUM_URL = "http://127.0.0.1:4723/";
    private static final String ANDROID_SWAGLABS_APK = System.getProperty("user.dir") + "/src/test/resources/apps/Android.SauceLabs.Mobile.Sample.app.2.7.1.apk";
    private static final String IOS_APP_PATH = System.getProperty("user.dir") + "/src/test/resources/apps/iOS.Simulator.SauceLabs.Mobile.Sample.app.2.7.1.app";

    @Override
    public AppiumDriver get() {
        if (DriverManager.getDriver() != null) {
            return DriverManager.getDriver();
        }

        String platform = System.getProperty("platform");

        if (platform == null) {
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
                if (udid == null || udid.contains("emulator") || udid.contains("5554")) {
                    udid = null;
                }

                XCUITestOptions options = new XCUITestOptions()
                        .setPlatformName("iOS")
                        .setAutomationName("XCUITest")
                        .setDeviceName("iPhone 15")
                        .setPlatformVersion("26.5")
                        .setApp(IOS_APP_PATH)
                        .setWdaLocalPort(8100)
                        .setClearSystemFiles(true)
                        .setNoReset(true)
                        .setFullReset(false);

                options.setCapability("appium:waitForIdleTimeout", 600);
                if (udid != null) {
                    options.setUdid(udid);
                }

                driver = new IOSDriver(new URL(APPIUM_URL), options);
            } else {
                if (udid == null || udid.contains("-")) {
                    udid = "emulator-5554";
                }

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
            DriverManager.setDriver(driver);

            return driver;

        } catch (Exception e) {
            throw new RuntimeException("CRITICAL: Failed to initialize AppiumDriver for platform: " + platform, e);
        }
    }
}