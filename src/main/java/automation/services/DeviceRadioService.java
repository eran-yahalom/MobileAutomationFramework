//package automation.services;
//
//import automation.components.QuickSettingsCurtain;
//import automation.utils.ConfigurationsUtils;
//import com.google.inject.Inject;
//import com.google.inject.Provider;
//import io.appium.java_client.AppiumDriver;
//import io.cucumber.guice.ScenarioScoped;
//
//import java.io.BufferedReader;
//import java.io.InputStreamReader;
//import java.time.Duration;
//import java.util.ArrayList;
//import java.util.List;
//import java.util.Locale;
//import java.util.Objects;
//import java.util.concurrent.TimeUnit;
//import java.util.function.BooleanSupplier;
//
//@ScenarioScoped
//public class DeviceRadioService {
//
//    private static final String DEFAULT_ANDROID_UDID = "f1aaaa8d";
//    private static final Duration RADIO_TIMEOUT = Duration.ofSeconds(10);
//    private static final Duration POLL_INTERVAL = Duration.ofMillis(500);
//    private static final Duration ADB_TIMEOUT = Duration.ofSeconds(10);
//
//    private final Provider<AppiumDriver> driverProvider;
//    private final QuickSettingsCurtain curtain;
//
//    @Inject
//    public DeviceRadioService(Provider<AppiumDriver> driverProvider) {
//        this.driverProvider = Objects.requireNonNull(driverProvider, "Provider<AppiumDriver> must not be null");
//        AppiumDriver driver = Objects.requireNonNull(this.driverProvider.get(), "AppiumDriver must not be null");
//        this.curtain = new QuickSettingsCurtain(driver);
//    }
//
//    public DeviceRadioService(AppiumDriver driver) {
//        AppiumDriver nonNullDriver = Objects.requireNonNull(driver, "AppiumDriver must not be null");
//        this.driverProvider = () -> nonNullDriver;
//        this.curtain = new QuickSettingsCurtain(nonNullDriver);
//    }
//
////    public boolean setWifi(boolean enable) {
////        try {
////            curtain.setWifiEnabled(enable);
////            waitForState(
////                    () -> isWifiEnabled() == enable,
////                    RADIO_TIMEOUT,
////                    "Timed out waiting for Wi-Fi state=" + enable
////            );
////            return true;
////        } catch (Exception e) {
////            return false;
////        }
////    }
//
//    public boolean setBluetooth(boolean enable) {
//        try {
//            curtain.setBluetoothEnabled(enable);
//            waitForState(
//                    () -> isBluetoothEnabled() == enable,
//                    RADIO_TIMEOUT,
//                    "Timed out waiting for Bluetooth state=" + enable
//            );
//            return true;
//        } catch (Exception e) {
//            return false;
//        }
//    }
//
////    public boolean isWifiEnabled() {
////        String out = runAdb(resolveUdid(), List.of("shell", "settings", "get", "global", "wifi_on"));
////        return "1".equals(out.trim());
////    }
//
////    public boolean isBluetoothEnabled() {
////        String udid = resolveUdid();
////        String setting = runAdb(udid, List.of("shell", "settings", "get", "global", "bluetooth_on")).trim();
////        if ("1".equals(setting)) {
////            return true;
////        }
////        String dumpsys = runAdb(udid, List.of("shell", "dumpsys", "bluetooth_manager"));
////        return dumpsys.contains("enabled: true") || dumpsys.contains("state: ON");
////    }
////
////    private String resolveUdid() {
////        String sysUdid = System.getProperty("udid");
////        if (isNonBlank(sysUdid)) {
////            return sysUdid.trim();
////        }
////
////        String envUdid = System.getenv("UDID");
////        if (isNonBlank(envUdid)) {
////            return envUdid.trim();
////        }
////
////        try {
////            AppiumDriver driver = driverProvider.get();
////            if (driver != null && driver.getCapabilities() != null) {
////                Object capUdid = driver.getCapabilities().getCapability("udid");
////                if (capUdid == null) {
////                    capUdid = driver.getCapabilities().getCapability("appium:udid");
////                }
////                if (capUdid != null && isNonBlank(capUdid.toString())) {
////                    return capUdid.toString().trim();
////                }
////            }
////        } catch (Exception ignored) {
////            // Fall back to global.properties if capabilities are unavailable.
////        }
////
////        String propUdid = readGlobalUdid();
////        if (isNonBlank(propUdid)) {
////            return propUdid.trim();
////        }
////
////        return DEFAULT_ANDROID_UDID;
////    }
////
////    private String readGlobalUdid() {
////        try {
////            String androidUdid = ConfigurationsUtils.readGlobalProperty("android.udid");
////            if (isNonBlank(androidUdid)) {
////                return androidUdid;
////            }
////            return ConfigurationsUtils.readGlobalProperty("udid");
////        } catch (Throwable ignored) {
////            return null;
////        }
////    }
//
////    private void waitForState(BooleanSupplier condition, Duration timeout, String failureMessage) {
////        long deadline = System.currentTimeMillis() + timeout.toMillis();
////        while (System.currentTimeMillis() < deadline) {
////            if (condition.getAsBoolean()) {
////                return;
////            }
////            sleep(POLL_INTERVAL);
////        }
////        throw new AssertionError(failureMessage);
////    }
//
//    private String runAdb(String udid, List<String> args) {
//        List<String> cmd = new ArrayList<>();
//        cmd.add("adb");
//        if (isNonBlank(udid)) {
//            cmd.add("-s");
//            cmd.add(udid.trim());
//        }
//        cmd.addAll(args);
//
//        try {
//            Process process = new ProcessBuilder(cmd)
//                    .redirectErrorStream(true)
//                    .start();
//
//            StringBuilder output = new StringBuilder();
//            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
//                String line;
//                while ((line = reader.readLine()) != null) {
//                    output.append(line).append('\n');
//                }
//            }
//
//            boolean finished = process.waitFor(ADB_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
//            if (!finished) {
//                process.destroyForcibly();
//                throw new RuntimeException("Timed out running adb command: " + String.join(" ", cmd));
//            }
//            return output.toString();
//        } catch (InterruptedException e) {
//            Thread.currentThread().interrupt();
//            throw new RuntimeException("Interrupted while running adb command: " + String.join(" ", cmd), e);
//        } catch (Exception e) {
//            throw new RuntimeException("Failed running adb command for device " + udid, e);
//        }
//    }
//
//    private boolean isNonBlank(String value) {
//        return value != null && !value.isBlank();
//    }
//
//    private void sleep(Duration duration) {
//        try {
//            Thread.sleep(duration.toMillis());
//        } catch (InterruptedException e) {
//            Thread.currentThread().interrupt();
//        }
//    }
//    public boolean parseState(String state) {
//        return switch (state.toLowerCase(Locale.ROOT)) {
//            case "on", "enabled" -> true;
//            case "off", "disabled" -> false;
//            default -> throw new IllegalArgumentException("Unsupported state: " + state);
//        };
//    }
//
//    public boolean setAirplaneMode(boolean enable) {
//        try {
//            curtain.setAirplaneModeEnabled(enable);
//            long deadline = System.currentTimeMillis() + RADIO_TIMEOUT.toMillis();
//            while (System.currentTimeMillis() < deadline) {
//                if (isAirplaneModeEnabled() == enable) {
//                    return true;
//                }
//                sleep(POLL_INTERVAL);
//            }
//            return false;
//        } catch (Exception e) {
//            return false;
//        }
//    }
//
//    public boolean isAirplaneModeEnabled() {
//        String out = runAdb(resolveUdid(), List.of("shell", "settings", "get", "global", "airplane_mode_on"));
//        return "1".equals(out.trim());
//    }
//}