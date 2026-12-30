package automation.utils;

import io.appium.java_client.AppiumDriver;
import io.appium.java_client.InteractsWithApps;
import io.appium.java_client.LocksDevice;
import io.appium.java_client.android.AndroidDriver;
import lombok.extern.log4j.Log4j2;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Log4j2
public final class DeviceActionsUtils {

    private DeviceActionsUtils() {
    }

    /**
     * נועל את המסך (ואם הועבר durationSeconds > 0, פותח אוטומטית אחרי הזמן).
     */
    public static boolean lockScreenForXSeconds(AppiumDriver driver, long durationSeconds) {
        if (driver == null) {
            log.warn("[DEVICE] Cannot lock screen: AppiumDriver is null.");
            return false;
        }
        try {
            if (driver instanceof LocksDevice locksDevice) {
                if (durationSeconds > 0) {
                    locksDevice.lockDevice(Duration.ofSeconds(durationSeconds));
                } else {
                    locksDevice.lockDevice();
                }
                log.info("[DEVICE] Screen locked (duration={}s).", durationSeconds);
                return true;
            }
            log.warn("[DEVICE] Driver does not support LocksDevice.");
            return false;
        } catch (Exception e) {
            log.error("[DEVICE] Failed to lock screen.", e);
            return false;
        }
    }

    /**
     * פותח נעילת מסך (ב-Android מנסה unlockDevice אם המכשיר נעול).
     */
    public static boolean unlockScreen(AppiumDriver driver) {
        if (driver == null) {
            log.warn("[DEVICE] Cannot unlock screen: AppiumDriver is null.");
            return false;
        }
        try {
            if (driver instanceof AndroidDriver androidDriver) {
                if (androidDriver.isDeviceLocked()) {
                    androidDriver.unlockDevice();
                    log.info("[DEVICE] Android device unlocked.");
                }
                return true;
            }
            if (driver instanceof LocksDevice locksDevice) {
                locksDevice.unlockDevice();
                log.info("[DEVICE] Device unlocked.");
                return true;
            }
            log.warn("[DEVICE] Driver does not support unlocking.");
            return false;
        } catch (Exception e) {
            log.error("[DEVICE] Failed to unlock screen.", e);
            return false;
        }
    }

    /**
     * שולח את האפליקציה לרקע למספר שניות ומחזיר אותה לחזית.
     */
    public static boolean runAppInBackground(AppiumDriver driver, long seconds) {
        if (driver == null) {
            log.warn("[DEVICE] Cannot run app in background: AppiumDriver is null.");
            return false;
        }
        try {
            if (driver instanceof InteractsWithApps appDriver) {
                appDriver.runAppInBackground(Duration.ofSeconds(seconds));
                log.info("[DEVICE] App sent to background for {}s and brought back.", seconds);
                return true;
            }
            log.warn("[DEVICE] Driver does not support InteractsWithApps.");
            return false;
        } catch (Exception e) {
            log.error("[DEVICE] Failed to run app in background.", e);
            return false;
        }
    }

    /**
     * שולח לרקע ומחזיר לחזית עם activateApp.
     */
    public static boolean sendToBackgroundAndBringToFront(AppiumDriver driver, String appId, long waitSeconds) {
        if (driver == null) {
            log.warn("[DEVICE] Cannot bring app to front: AppiumDriver is null.");
            return false;
        }
        try {
            if (!(driver instanceof InteractsWithApps appDriver)) {
                log.warn("[DEVICE] Driver does not support InteractsWithApps.");
                return false;
            }
            appDriver.runAppInBackground(Duration.ofSeconds(waitSeconds));
            appDriver.activateApp(appId);
            log.info("[DEVICE] Activated app [{}] back to foreground.", appId);
            return true;
        } catch (Exception e) {
            log.error("[DEVICE] Failed to send app [{}] to background and bring to front.", appId, e);
            return false;
        }
    }

    /**
     * סוגר את האפליקציה, מנקה את הנתונים שלה (ב-Android דרך pm clear) ומפעיל אותה מחדש.
     */
    public static boolean clearAndRelaunchApp(AppiumDriver driver, String appId) {
        if (driver == null) {
            log.warn("[DEVICE] Cannot clear and relaunch app: AppiumDriver is null.");
            return false;
        }
        if (appId == null || appId.isBlank()) {
            log.warn("[DEVICE] Cannot clear and relaunch app: appId is blank.");
            return false;
        }
        if (!(driver instanceof InteractsWithApps appDriver)) {
            log.warn("[DEVICE] Driver does not support InteractsWithApps.");
            return false;
        }

        String normalizedAppId = appId.trim();
        try {
            try {
                appDriver.terminateApp(normalizedAppId);
                log.info("[DEVICE] Terminated app [{}] before clear.", normalizedAppId);
            } catch (Exception e) {
                log.warn("[DEVICE] terminateApp before clear failed for [{}]: {}", normalizedAppId, e.getMessage());
            }

            if (driver instanceof AndroidDriver) {
                clearAndroidAppData(driver, normalizedAppId);
            } else {
                log.info("[DEVICE] Non-Android driver; skipping pm clear and relaunching [{}] via activateApp.", normalizedAppId);
            }

            appDriver.activateApp(normalizedAppId);
            log.info("[DEVICE] Relaunched app [{}].", normalizedAppId);
            return true;
        } catch (Exception e) {
            log.error("[DEVICE] Failed to clear and relaunch app [{}].", normalizedAppId, e);
            return false;
        }
    }

    private static void clearAndroidAppData(AppiumDriver driver, String packageName) {
        try {
            driver.executeScript(
                    "mobile: shell",
                    Map.of(
                            "command", "pm",
                            "args", List.of("clear", packageName)
                    )
            );
            log.info("[DEVICE] Cleared Android app data for [{}].", packageName);
        } catch (Exception e) {
            log.warn("[DEVICE] mobile: shell pm clear failed for [{}] ({}); continuing with activateApp.",
                    packageName, e.getMessage());
        }
    }
}