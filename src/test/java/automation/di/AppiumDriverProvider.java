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
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

public class AppiumDriverProvider implements Provider<AppiumDriver> {

    private static final String DEFAULT_APPIUM_URL = "http://127.0.0.1:4723/";
    private static final String REAL_DEVICE_APPIUM_URL = "http://127.0.0.1:4725/";
    private static final String ANDROID_SWAGLABS_APK =
            System.getProperty("user.dir") + "/src/test/resources/apps/Android.SauceLabs.Mobile.Sample.app.2.7.1.apk";
    private static final String IOS_APP_PATH =
            System.getProperty("user.dir") + "/src/test/resources/apps/iOS.Simulator.SauceLabs.Mobile.Sample.app.2.7.1.app";
    private static final String DEFAULT_IOS_UDID = "A61883F1-D2C5-46E0-99E6-462DF145AC38";
    private static final String DEFAULT_ANDROID_UDID = "emulator-5554";

    private static final ConcurrentHashMap<Long, Object> THREAD_LOCKS = new ConcurrentHashMap<>();

    @Override
    public AppiumDriver get() {
        long threadId = Thread.currentThread().threadId();
        Object lock = THREAD_LOCKS.computeIfAbsent(threadId, id -> new Object());

        synchronized (lock) {
            AppiumDriver existing = DriverManager.getDriver();
            if (existing != null) {
                return existing;
            }

            String rawUdid = resolveThreadUdid();
            String platform = resolvePlatform(rawUdid);
            String udid;

            try {
                AppiumDriver driver;

                if ("ios".equals(platform)) {
                    udid = resolveIosUdid(rawUdid);

                    URL serverUrl = URI.create(resolveAppiumUrl(udid, platform)).toURL();
                    int wdaPort = resolveFreePort(parsePortOrNull(DriverManager.getSystemPort()), 8100);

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
                    udid = resolveAndroidUdid(rawUdid);

                    boolean isEmulator = udid.startsWith("emulator-");
                    URL serverUrl = URI.create(resolveAppiumUrl(udid, platform)).toURL();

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
                            .setNoReset(!isEmulator)
                            .setFullReset(false)
                            .setNewCommandTimeout(Duration.ofSeconds(180));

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
                        "CRITICAL: Failed to initialize AppiumDriver for platform: " + platform + ", udid: " + rawUdid, e
                );
            }
        }
    }

    private String resolveThreadUdid() {
        String driverUdid = DriverManager.getUdid();
        if (driverUdid != null && !driverUdid.isBlank()) {
            return driverUdid.trim();
        }
        String sysUdid = System.getProperty("udid");
        if (sysUdid != null && !sysUdid.isBlank()) {
            return sysUdid.trim();
        }
        return "";
    }

    private String resolvePlatform(String udid) {
        if (udid != null && !udid.isBlank()) {
            if (udid.startsWith("emulator-")) {
                return "android";
            }
            if (isIosUdid(udid)) {
                return "ios";
            }
        }

        String prop = System.getProperty("platform");
        if (prop == null || prop.isBlank()) {
            prop = ConfigurationsUtils.readGlobalProperty("platform");
        }
        if (prop != null && !prop.isBlank()) {
            String normalized = prop.toLowerCase(Locale.ROOT).trim();
            if ("ios".equals(normalized) || "android".equals(normalized)) {
                return normalized;
            }
        }
        return "android";
    }

    private String resolveAndroidUdid(String currentUdid) {
        if (currentUdid != null && !currentUdid.isBlank() && !isIosUdid(currentUdid)) {
            return currentUdid.trim();
        }
        String fromProps = ConfigurationsUtils.readGlobalProperty("android.udid");
        if (fromProps != null && !fromProps.isBlank()) {
            return fromProps.trim();
        }
        return DEFAULT_ANDROID_UDID;
    }

    private String resolveIosUdid(String currentUdid) {
        if (currentUdid != null && !currentUdid.isBlank() && !currentUdid.startsWith("emulator-")) {
            return currentUdid.trim();
        }
        String fromProps = ConfigurationsUtils.readGlobalProperty("ios.udid");
        if (fromProps != null && !fromProps.isBlank()) {
            return fromProps.trim();
        }
        return DEFAULT_IOS_UDID;
    }

    private boolean isIosUdid(String udid) {
        return udid != null && udid.matches("[0-9A-Fa-f-]{20,}");
    }

    private String resolveAppiumUrl(String udid, String platform) {
        String sysProp = System.getProperty("appium.url");
        if (sysProp != null && !sysProp.isBlank()) {
            return sysProp.trim();
        }
        if ("f1aaaa8d".equals(udid)) {
            return REAL_DEVICE_APPIUM_URL;
        }
        if ("ios".equals(platform) && isIosUdid(udid)) {
            return REAL_DEVICE_APPIUM_URL;
        }
        return DEFAULT_APPIUM_URL;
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