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
import java.net.URI;
import java.net.URL;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

public class AppiumDriverProvider implements Provider<AppiumDriver> {

    private static final String DEFAULT_APPIUM_URL = "http://127.0.0.1:4723/";
    private static final String ONEPLUS_APPIUM_URL = "http://127.0.0.1:4725/";
    private static final String ANDROID_SWAGLABS_APK =
            System.getProperty("user.dir") + "/src/test/resources/apps/Android.SauceLabs.Mobile.Sample.app.2.7.1.apk";
    private static final String IOS_APP_PATH =
            System.getProperty("user.dir") + "/src/test/resources/apps/iOS.Simulator.SauceLabs.Mobile.Sample.app.2.7.1.app";
    private static final String DEFAULT_IOS_UDID = "A61883F1-D2C5-46E0-99E6-462DF145AC38";
    private static final String DEFAULT_ANDROID_UDID = "emulator-5554";

    private static final ConcurrentHashMap<Long, Object> THREAD_LOCKS = new ConcurrentHashMap<>();

    @Override
    public AppiumDriver get() {
        long threadId = Thread.currentThread().getId();
        Object lock = THREAD_LOCKS.computeIfAbsent(threadId, id -> new Object());

        synchronized (lock) {
            AppiumDriver existing = DriverManager.getDriver();
            if (existing != null) {
                return existing;
            }

            String udid = DriverManager.getUdid();
            String platform = resolvePlatform(udid);

            try {
                AppiumDriver driver;

                if ("ios".equals(platform)) {
                    if (udid == null || udid.isBlank() || udid.startsWith("emulator-")) {
                        udid = DEFAULT_IOS_UDID;
                    }

                    URL serverUrl = URI.create(resolveAppiumUrl(udid)).toURL();
                    int wdaPort = resolveFreePort(null, 8100);

                    XCUITestOptions options = new XCUITestOptions()
                            .setPlatformName("iOS")
                            .setAutomationName("XCUITest")
                            .setDeviceName("iPhone 15")
                            .setPlatformVersion("26.5")
                            .setUdid(udid)
                            .setApp(IOS_APP_PATH)
                            .setWdaLocalPort(wdaPort)
                            .setNoReset(true)
                            .setFullReset(false)
                            .setWdaLaunchTimeout(Duration.ofSeconds(60))
                            .setWdaConnectionTimeout(Duration.ofSeconds(60));

                    options.setCapability("appium:waitForIdleTimeout", 10);
                    options.setCapability("appium:shouldTerminateApp", true);
                    options.setCapability("appium:wdaStartupRetries", 2);
                    options.setCapability("appium:wdaStartupRetryInterval", 10000);
                    options.setCapability("appium:useNewWDA", false);

                    driver = new IOSDriver(serverUrl, options);
                } else {
                    if (udid == null || udid.isBlank() || udid.matches("[0-9A-Fa-f-]{20,}")) {
                        udid = DEFAULT_ANDROID_UDID;
                    }

                    boolean isEmulator = udid.startsWith("emulator-");
                    URL serverUrl = URI.create(resolveAppiumUrl(udid)).toURL();

                    Integer preferredSysPort = parsePortOrNull(DriverManager.getSystemPort());
                    int fallbackPort = isEmulator ? 8200 : 8204;
                    int systemPort = resolveFreePort(preferredSysPort, fallbackPort);

                    UiAutomator2Options options = new UiAutomator2Options()
                            .setPlatformName("Android")
                            .setAutomationName("UiAutomator2")
                            .setUdid(udid)
                            .setSystemPort(systemPort)
                            .setAppPackage("com.swaglabsmobileapp")
                            .setAppActivity(".SplashActivity")
                            .setAppWaitActivity("*")
                            .setAutoGrantPermissions(true)
                            .setNoReset(!isEmulator) // true למכשיר פיזי (עוקף pm clear), false לאמולטור
                            .setFullReset(false)
                            .setNewCommandTimeout(Duration.ofSeconds(180));

                    // באמולטור אפשר להתקין/לאפס עם APK; במכשיר פיזי אם כבר מותקן עדיף לא לכפות התקנה חוזרת
                    if (isEmulator) {
                        options.setApp(ANDROID_SWAGLABS_APK);
                    }

                    options.setCapability("appium:forceAppLaunch", true);
                    options.setCapability("appium:shouldTerminateApp", true);

                    driver = new AndroidDriver(serverUrl, options);
                }

                driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
                DriverManager.setDriver(driver);
                return driver;

            } catch (Exception e) {
                throw new RuntimeException(
                        "CRITICAL: Failed to initialize AppiumDriver for platform: " + platform + ", udid: " + udid, e
                );
            }
        }
    }

    private String resolveAppiumUrl(String udid) {
        String sysProp = System.getProperty("appium.url");
        if (sysProp != null && !sysProp.isBlank()) {
            return sysProp.trim();
        }
        if ("f1aaaa8d".equals(udid)) {
            return ONEPLUS_APPIUM_URL;
        }
        return DEFAULT_APPIUM_URL;
    }

    private String resolvePlatform(String udid) {
        if (udid != null && !udid.isBlank()) {
            if (udid.startsWith("emulator-")) {
                return "android";
            }
            if (udid.matches("[0-9A-Fa-f-]{20,}")) {
                return "ios";
            }
        }

        String prop = System.getProperty("platform");
        if (prop == null || prop.isBlank()) {
            prop = ConfigurationsUtils.readGlobalProperty("platform");
        }
        return (prop == null || prop.isBlank()) ? "android" : prop.toLowerCase().trim();
    }

    private Integer parsePortOrNull(Object portValue) {
        if (portValue == null) {
            return null;
        }
        if (portValue instanceof Integer i) {
            return i > 0 ? i : null;
        }
        String str = portValue.toString().trim();
        if (str.isBlank()) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(str);
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private int resolveFreePort(Integer preferredPort, int fallbackPort) {
        int candidate = (preferredPort != null && preferredPort > 0) ? preferredPort : fallbackPort;
        if (isPortFree(candidate)) {
            return candidate;
        }
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            return fallbackPort;
        }
    }

    private boolean isPortFree(int port) {
        try (ServerSocket socket = new ServerSocket(port)) {
            socket.setReuseAddress(true);
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}