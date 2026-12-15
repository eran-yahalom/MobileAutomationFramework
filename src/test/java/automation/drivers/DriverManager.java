package automation.drivers;

import io.appium.java_client.AppiumDriver;
import lombok.extern.log4j.Log4j2;

@Log4j2
public class DriverManager {
    private static final ThreadLocal<AppiumDriver> driverThreadLocal = new ThreadLocal<>();
    private static final ThreadLocal<String> udidThreadLocal = new ThreadLocal<>();
    private static final ThreadLocal<String> driverPortThreadLocal = new ThreadLocal<>(); // הפורט הפנימי (systemPort לאנדרואיד / wdaLocalPort ל-iOS)

    public static AppiumDriver getDriver() {
        return driverThreadLocal.get();
    }

    public static void setDriver(AppiumDriver driver) {
        log.info("[DRIVER] Setting new AppiumDriver instance for Thread ID: {}", Thread.currentThread().getId());
        driverThreadLocal.set(driver);
    }

    public static void setDeviceConfig(String udid, String driverPort) {
        log.info("[CONFIG] Caching device configuration for Thread ID: {} -> UDID: {}, Port: {}",
                Thread.currentThread().getId(), udid, driverPort);
        udidThreadLocal.set(udid);
        driverPortThreadLocal.set(driverPort);
    }

    public static String getUdid() {
        if (udidThreadLocal.get() == null) {
            String platform = System.getProperty("platform", "android");
            if (platform.equalsIgnoreCase("ios")) {
                log.warn("[CONFIG WARN] UDID was not found for iOS Thread ID: {}. Using fallback: A61883F1-D2C5-46E0-99E6-462DF145AC38", Thread.currentThread().getId());
                return "A61883F1-D2C5-46E0-99E6-462DF145AC38"; // האייפון 17 הווירטואלי שלך כגיבוי
            }
            log.warn("[CONFIG WARN] UDID was not found for Android Thread ID: {}. Using fallback: emulator-5554", Thread.currentThread().getId());
            return "emulator-5554";
        }
        return udidThreadLocal.get();
    }

    public static String getSystemPort() {
        if (driverPortThreadLocal.get() == null) {
            String platform = System.getProperty("platform", "android");
            String defaultPort = platform.equalsIgnoreCase("ios") ? "8100" : "8200";
            log.warn("[CONFIG WARN] Driver Port was not found for Thread ID: {}. Using fallback: {}", Thread.currentThread().getId(), defaultPort);
            return defaultPort;
        }
        return driverPortThreadLocal.get();
    }

    public static void quitDriver() {
        long threadId = Thread.currentThread().getId();

        if (driverThreadLocal.get() != null) {
            try {
                log.info("[DRIVER] Quitting AppiumDriver session for Thread ID: {}", threadId);
                driverThreadLocal.get().quit();
            } catch (Exception e) {
                log.error("[DRIVER ERROR] Failed to quit driver cleanly on Thread ID: {}. Message: {}", threadId, e.getMessage());
            } finally {
                driverThreadLocal.remove();
            }
        }

        udidThreadLocal.remove();
        driverPortThreadLocal.remove();
        log.info("[CONFIG] ThreadLocal memory cleared completely for Thread ID: {}", threadId);
    }
}