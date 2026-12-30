package automation.di;

import automation.device.ConnectedDeviceResolver.Platform;
import automation.device.DeviceDetailsDto;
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

    private static final String ANDROID_SWAGLABS_APK =
            System.getProperty("user.dir") + "/src/test/resources/apps/Android.SauceLabs.Mobile.Sample.app.2.7.1.apk";
    private static final String IOS_APP_PATH =
            System.getProperty("user.dir") + "/src/test/resources/apps/iOS.Simulator.SauceLabs.Mobile.Sample.app.2.7.1.app";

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

            boolean realDevice = ConfigurationsUtils.isRealDevice();
            String rawUdid = resolveThreadUdid();
            String platform = resolvePlatform(rawUdid);
            Platform platformEnum = "ios".equals(platform) ? Platform.IOS : Platform.ANDROID;
            DriverManager.setActivePlatform(platformEnum);

            String udid = "";

            try {
                AppiumDriver driver;

                if ("ios".equals(platform)) {
                    udid = resolveIosUdid(rawUdid);
                    int appiumPort = resolveAppiumPort(platform, realDevice);
                    AppiumServerStarter.ensureServerRunning(appiumPort);

                    URL serverUrl = URI.create(resolveAppiumUrl(appiumPort)).toURL();
                    int wdaPort = resolveFreePort(resolvePreferredSystemPort(platformEnum), 8100);

                    saveDeviceDetails(
                            platformEnum,
                            udid,
                            ConfigurationsUtils.getConfig("ios.bundle.id", "com.saucelabs.mydemoapp.rn"),
                            String.valueOf(wdaPort),
                            "iPhone 15",
                            "26.5",
                            null,
                            false
                    );
                    driver = new IOSDriver(serverUrl, buildIosOptions(udid, wdaPort));
                    syncCapabilitiesToDetails(platformEnum, driver, false);
                } else {
                    udid = resolveAndroidUdid(rawUdid, realDevice);
                    boolean isEmulator = udid.startsWith("emulator-") || !realDevice;

                    int appiumPort = resolveAppiumPort(platform, realDevice);
                    AppiumServerStarter.ensureServerRunning(appiumPort);

                    URL serverUrl = URI.create(resolveAppiumUrl(appiumPort)).toURL();

                    int fallbackSystemPort = realDevice
                            ? ConfigurationsUtils.getConfigInt("android.real.system.port", 8204)
                            : ConfigurationsUtils.getConfigInt("android.emulator.system.port", 8200);
                    int systemPort = resolveFreePort(resolvePreferredSystemPort(platformEnum), fallbackSystemPort);

                    saveDeviceDetails(
                            platformEnum,
                            udid,
                            "com.swaglabsmobileapp",
                            String.valueOf(systemPort),
                            null,
                            null,
                            ".SplashActivity",
                            isEmulator
                    );
                    driver = new AndroidDriver(serverUrl, buildAndroidOptions(udid, systemPort, isEmulator));
                    syncCapabilitiesToDetails(platformEnum, driver, isEmulator);
                }

                driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
                DriverManager.setDriver(driver);
                return driver;

            } catch (Exception e) {
                String effectiveUdid = (udid == null || udid.isBlank()) ? rawUdid : udid;
                throw new RuntimeException(
                        "CRITICAL: Failed to initialize AppiumDriver for platform: " + platform
                                + ", realDevice: " + realDevice + ", udid: " + effectiveUdid,
                        e
                );
            }
        }
    }

    private void saveDeviceDetails(
            Platform platform,
            String udid,
            String appId,
            String port,
            String deviceName,
            String osVersion,
            String appActivity,
            boolean emulator
    ) {
        DeviceDetailsDto existing = DriverManager.getDetails(platform);
        DriverManager.setDetails(new DeviceDetailsDto(
                platform,
                udid,
                (appId != null && !appId.isBlank()) ? appId : (existing != null ? existing.appId() : null),
                port,
                (deviceName != null && !deviceName.isBlank()) ? deviceName : (existing != null ? existing.deviceName() : null),
                (osVersion != null && !osVersion.isBlank()) ? osVersion : (existing != null ? existing.osVersion() : null),
                (appActivity != null && !appActivity.isBlank()) ? appActivity : (existing != null ? existing.appActivity() : null),
                emulator
        ));
    }

    private void syncCapabilitiesToDetails(Platform platform, AppiumDriver driver, boolean emulator) {
        if (driver == null || driver.getCapabilities() == null) {
            return;
        }
        DeviceDetailsDto existing = DriverManager.getDetails(platform);
        Object capDeviceName = driver.getCapabilities().getCapability("deviceName");
        Object capPlatformVersion = driver.getCapabilities().getCapability("platformVersion");

        String deviceName = capDeviceName != null
                ? capDeviceName.toString()
                : (existing != null ? existing.deviceName() : null);
        String osVersion = capPlatformVersion != null
                ? capPlatformVersion.toString()
                : (existing != null ? existing.osVersion() : null);

        DriverManager.setDetails(new DeviceDetailsDto(
                platform,
                existing != null ? existing.udid() : null,
                existing != null ? existing.appId() : null,
                existing != null ? existing.port() : null,
                deviceName,
                osVersion,
                existing != null ? existing.appActivity() : null,
                emulator
        ));
    }

    private UiAutomator2Options buildAndroidOptions(String udid, int systemPort, boolean isEmulator) {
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
        return options;
    }

    private XCUITestOptions buildIosOptions(String udid, int wdaPort) {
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
        return options;
    }

    private String resolveThreadUdid() {
        String sysUdid = System.getProperty("udid");
        if (sysUdid != null && !sysUdid.isBlank()) {
            return sysUdid.trim();
        }
        String driverUdid = DriverManager.getUdid();
        if (driverUdid != null && !driverUdid.isBlank()) {
            return driverUdid.trim();
        }
        return "";
    }

    private String resolvePlatform(String udid) {
        String prop = ConfigurationsUtils.getConfig("platform", null);
        if (prop != null && !prop.isBlank()) {
            String normalized = prop.toLowerCase(Locale.ROOT).trim();
            if ("ios".equals(normalized) || "android".equals(normalized)) {
                return normalized;
            }
        }
        if (udid != null && !udid.isBlank()) {
            if (udid.startsWith("emulator-")) {
                return "android";
            }
            if (isIosUdid(udid)) {
                return "ios";
            }
        }
        return "android";
    }

    private String resolveAndroidUdid(String currentUdid, boolean realDevice) {
        String configuredReal = ConfigurationsUtils.getConfig("android.udid", "f1aaaa8d");
        String configuredEmu = ConfigurationsUtils.getConfig("android.emulator.udid", "emulator-5554");

        String explicitSysUdid = System.getProperty("udid");
        if (explicitSysUdid != null && !explicitSysUdid.isBlank() && !isIosUdid(explicitSysUdid)) {
            return explicitSysUdid.trim();
        }

        if (realDevice) {
            return configuredReal;
        }

        if (currentUdid != null && currentUdid.startsWith("emulator-")) {
            return currentUdid.trim();
        }
        return configuredEmu;
    }

    private String resolveIosUdid(String currentUdid) {
        String explicitSysUdid = System.getProperty("udid");
        if (explicitSysUdid != null && !explicitSysUdid.isBlank() && !explicitSysUdid.startsWith("emulator-")) {
            return explicitSysUdid.trim();
        }
        if (currentUdid != null && !currentUdid.isBlank() && !currentUdid.startsWith("emulator-")) {
            return currentUdid.trim();
        }
        return ConfigurationsUtils.getConfig("ios.udid", "A61883F1-D2C5-46E0-99E6-462DF145AC38");
    }

    private boolean isIosUdid(String udid) {
        return udid != null && udid.matches("[0-9A-Fa-f-]{20,}");
    }

    private int resolveAppiumPort(String platform, boolean realDevice) {
        String sysProp = System.getProperty("appium.port");
        if (sysProp != null && !sysProp.isBlank()) {
            return Integer.parseInt(sysProp.trim());
        }

        String sysUrl = System.getProperty("appium.url");
        if (sysUrl != null && !sysUrl.isBlank()) {
            URI uri = URI.create(normalizeUrl(sysUrl.trim()));
            if (uri.getPort() > 0) {
                return uri.getPort();
            }
        }

        int defaultPort = ConfigurationsUtils.getConfigInt("default.appium.port", 4723);
        int realPort = ConfigurationsUtils.getConfigInt("real.device.appium.port", 4725);

        if ("ios".equals(platform)) {
            return realDevice ? realPort : defaultPort;
        }
        return realDevice ? realPort : defaultPort;
    }

    private String resolveAppiumUrl(int port) {
        String sysProp = System.getProperty("appium.url");
        if (sysProp != null && !sysProp.isBlank()) {
            return normalizeUrl(sysProp.trim());
        }
        return "http://127.0.0.1:" + port + "/";
    }

    private String normalizeUrl(String url) {
        return url.endsWith("/") ? url : url + "/";
    }

    private Integer resolvePreferredSystemPort(Platform platform) {
        Integer fromSys = parsePortOrNull(System.getProperty("systemPort"));
        if (fromSys != null) {
            return fromSys;
        }
        DeviceDetailsDto details = DriverManager.getDetails(platform);
        return parsePortOrNull(details != null ? details.port() : null);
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