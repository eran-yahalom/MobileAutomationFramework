package automation.components;

import com.google.inject.Inject;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;
import io.cucumber.guice.ScenarioScoped;
import lombok.extern.log4j.Log4j2;
import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebElement;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

@Log4j2
@ScenarioScoped
public class QuickSettingsCurtain {

    private static final Duration RADIO_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration POLL_INTERVAL = Duration.ofMillis(500);
    private static final Duration ADB_TIMEOUT = Duration.ofSeconds(10);
    private static final String DEFAULT_ANDROID_UDID = "f1aaaa8d";
    private static final int MAX_SCROLL_ATTEMPTS = 3;
    private static final Duration CURTAIN_SETTLE_DELAY = Duration.ofMillis(500);

    private static final By WIFI_TILE = By.xpath(
            "//*[contains(@content-desc,'Wi-Fi') or contains(@content-desc,'Internet') or @text='Wi-Fi' or @text='Internet']"
    );
    private static final By BLUETOOTH_TILE = By.xpath(
            "//*[contains(@content-desc,'Bluetooth') or @text='Bluetooth']"
    );
    private static final By AIRPLANE_TILE = By.xpath(
            "//*[contains(@content-desc,'Airplane') or contains(@content-desc,'Flight') " +
                    "or contains(@content-desc,'טיסה') or contains(@content-desc,'מצב טיסה') " +
                    "or @text='Airplane mode' or @text='Flight mode' " +
                    "or @text='מצב טיסה' or @text='טיסה']"
    );


    private final AppiumDriver driver;

    @Inject
    public QuickSettingsCurtain(AppiumDriver driver) {
        this.driver = Objects.requireNonNull(driver, "AppiumDriver must not be null");
    }

    public boolean parseState(String state) {
        return switch (state.toLowerCase(Locale.ROOT)) {
            case "on", "enabled" -> true;
            case "off", "disabled" -> false;
            default -> throw new IllegalArgumentException("Unsupported state: " + state);
        };
    }

    public void open() {
        runAdb(resolveUdid(), List.of("shell", "cmd", "statusbar", "expand-settings"));
        sleep(CURTAIN_SETTLE_DELAY);
    }

    public void close() {
        runAdb(resolveUdid(), List.of("shell", "cmd", "statusbar", "collapse"));
        sleep(CURTAIN_SETTLE_DELAY);
    }

    public void setWifiEnabled(boolean enable) {
        setTileEnabled("Wi-Fi", WIFI_TILE, enable);
    }

    public void setBluetoothEnabled(boolean enable) {
        setTileEnabled("Bluetooth", BLUETOOTH_TILE, enable);
    }

    public void setAirplaneModeEnabled(boolean enable) {
        setTileEnabled("Airplane mode", AIRPLANE_TILE, enable);
    }

    public boolean setWifi(boolean enable) {
        try {
            setWifiEnabled(enable);
            waitForState(
                    () -> isWifiEnabled() == enable,
                    RADIO_TIMEOUT,
                    "Timed out waiting for Wi-Fi state=" + enable
            );
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean setBluetooth(boolean enable) {
        try {
            setBluetoothEnabled(enable);
            waitForState(
                    () -> isBluetoothEnabled() == enable,
                    RADIO_TIMEOUT,
                    "Timed out waiting for Bluetooth state=" + enable
            );
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean setAirplaneMode(boolean enable) {
        try {
            setAirplaneModeEnabled(enable);
            waitForState(
                    () -> isAirplaneModeEnabled() == enable,
                    RADIO_TIMEOUT,
                    "Timed out waiting for Airplane mode state=" + enable
            );
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isWifiEnabled() {
        String out = runAdb(resolveUdid(), List.of("shell", "settings", "get", "global", "wifi_on"));
        return "1".equals(out.trim());
    }

    public boolean isBluetoothEnabled() {
        String udid = resolveUdid();
        String setting = runAdb(udid, List.of("shell", "settings", "get", "global", "bluetooth_on")).trim();
        if ("1".equals(setting)) {
            return true;
        }
        String dumpsys = runAdb(udid, List.of("shell", "dumpsys", "bluetooth_manager"));
        return dumpsys.contains("enabled: true") || dumpsys.contains("state: ON");
    }

    public boolean isAirplaneModeEnabled() {
        String out = runAdb(resolveUdid(), List.of("shell", "settings", "get", "global", "airplane_mode_on"));
        return "1".equals(out.trim());
    }

    private void setTileEnabled(String tileName, By locator, boolean enable) {
        open();
        try {
            WebElement tile = findOrSwipeToTile(locator);
            boolean current = isTileEnabled(tile);
            if (current != enable) {
                clickTileSafely(tile, locator);
            }
        } finally {
            close();
        }
    }

    private WebElement findOrSwipeToTile(By locator) {
        for (int attempt = 0; attempt < MAX_SCROLL_ATTEMPTS; attempt++) {
            List<WebElement> matches = driver.findElements(locator);
            if (!matches.isEmpty()) {
                return matches.get(0);
            }
            driver.findElement(AppiumBy.androidUIAutomator(
                    "new UiScrollable(new UiSelector().scrollable(true)).scrollForward()"
            ));
        }
        throw new IllegalStateException("Quick Settings tile not found: " + locator);
    }

    private void clickTileSafely(WebElement tile, By locator) {
        try {
            tile.click();
        } catch (StaleElementReferenceException e) {
            driver.findElements(locator).stream().findFirst().orElseThrow(() -> e).click();
        }
    }

    private boolean isTileEnabled(WebElement tile) {
        String checked = tile.getAttribute("checked");
        String selected = tile.getAttribute("selected");
        String desc = tile.getAttribute("content-desc");

        if ("true".equalsIgnoreCase(checked) || "true".equalsIgnoreCase(selected)) {
            return true;
        }
        if (desc != null) {
            String lower = desc.toLowerCase(Locale.ROOT);
            if (lower.contains("off") || lower.contains("disabled")) {
                return false;
            }
            if (lower.contains("on") || lower.contains("enabled") || lower.contains("connected")) {
                return true;
            }
        }
        return false;
    }

    private String resolveUdid() {
        String sysUdid = System.getProperty("udid");
        if (isNonBlank(sysUdid)) {
            return sysUdid.trim();
        }

        String envUdid = System.getenv("UDID");
        if (isNonBlank(envUdid)) {
            return envUdid.trim();
        }

        try {
            if (driver.getCapabilities() != null) {
                Object capUdid = driver.getCapabilities().getCapability("udid");
                if (capUdid == null) {
                    capUdid = driver.getCapabilities().getCapability("appium:udid");
                }
                if (capUdid != null && isNonBlank(capUdid.toString())) {
                    return capUdid.toString().trim();
                }
            }
        } catch (Exception ignored) {
            // Fall back to the default physical device UDID if capabilities are unavailable.
        }

        return DEFAULT_ANDROID_UDID;
    }

    private String runAdb(String udid, List<String> args) {
        List<String> cmd = new ArrayList<>();
        cmd.add("adb");
        if (isNonBlank(udid)) {
            cmd.add("-s");
            cmd.add(udid.trim());
        }
        cmd.addAll(args);

        try {
            Process process = new ProcessBuilder(cmd)
                    .redirectErrorStream(true)
                    .start();

            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append('\n');
                }
            }

            boolean finished = process.waitFor(ADB_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new RuntimeException("Timed out running adb command: " + String.join(" ", cmd));
            }
            if (process.exitValue() != 0) {
                throw new RuntimeException("adb command failed (" + process.exitValue() + "): " + output.toString().trim());
            }
            return output.toString();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while running adb command: " + String.join(" ", cmd), e);
        } catch (Exception e) {
            throw new RuntimeException("Failed running adb command for device " + udid, e);
        }
    }

    private void waitForState(BooleanSupplier condition, Duration timeout, String failureMessage) {
        long deadline = System.currentTimeMillis() + timeout.toMillis();
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            sleep(POLL_INTERVAL);
        }
        throw new AssertionError(failureMessage);
    }

    private boolean isNonBlank(String value) {
        return value != null && !value.isBlank();
    }

    private void sleep(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }


}