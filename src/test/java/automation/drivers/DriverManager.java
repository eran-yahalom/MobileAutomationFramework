package automation.drivers;

import io.appium.java_client.AppiumDriver;
import lombok.extern.log4j.Log4j2;

@Log4j2
public class DriverManager {
    private static final ThreadLocal<AppiumDriver> driverThreadLocal = new ThreadLocal<>();
    private static final ThreadLocal<String> udidThreadLocal = new ThreadLocal<>();
    private static final ThreadLocal<String> driverPortThreadLocal = new ThreadLocal<>();

    public static AppiumDriver getDriver() {
        return driverThreadLocal.get();
    }

    public static void setDriver(AppiumDriver driver) {
        log.info("[DRIVER] Setting new AppiumDriver instance for Thread ID: {}", Thread.currentThread().threadId());
        driverThreadLocal.set(driver);
    }

    public static void setDeviceConfig(String udid, String driverPort) {
        log.info("[CONFIG] Caching device configuration for Thread ID: {} -> UDID: {}, Port: {}",
                Thread.currentThread().threadId(), udid, driverPort);
        udidThreadLocal.set(udid);
        driverPortThreadLocal.set(driverPort);
    }

    public static String getUdid() {
        String udid = udidThreadLocal.get();
        if (udid == null || udid.isBlank()) {
            log.warn("[CONFIG WARN] UDID was not found for Thread ID: {}. Returning null (no cross-platform fallback).",
                    Thread.currentThread().threadId());
            return null;
        }
        return udid;
    }

    public static String getSystemPort() {
        String port = driverPortThreadLocal.get();
        if (port == null || port.isBlank()) {
            log.warn("[CONFIG WARN] Driver Port was not found for Thread ID: {}. Returning null.",
                    Thread.currentThread().threadId());
            return null;
        }
        return port;
    }

    public static void removeDriver() {
        long threadId = Thread.currentThread().threadId();
        driverThreadLocal.remove();
        log.debug("[DRIVER] Removed AppiumDriver ThreadLocal reference for Thread ID: {}", threadId);
    }

    public static void clearDeviceConfig() {
        long threadId = Thread.currentThread().threadId();
        udidThreadLocal.remove();
        driverPortThreadLocal.remove();
        log.debug("[CONFIG] Cleared UDID and port ThreadLocal references for Thread ID: {}", threadId);
    }

    public static void quitDriver() {
        long threadId = Thread.currentThread().threadId();
        AppiumDriver currentDriver = driverThreadLocal.get();

        if (currentDriver != null) {
            try {
                log.info("[DRIVER] Quitting AppiumDriver session for Thread ID: {}", threadId);
                currentDriver.quit();
            } catch (Exception e) {
                log.error("[DRIVER ERROR] Failed to quit driver cleanly on Thread ID: {}. Message: {}",
                        threadId, e.getMessage());
            } finally {
                removeDriver();
            }
        } else {
            removeDriver();
        }
    }
}