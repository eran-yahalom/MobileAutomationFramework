package automation.device;

import lombok.extern.log4j.Log4j2;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Log4j2
public class ConnectedDeviceResolver {

    private static final ConnectedDeviceResolver RESOLVER = new ConnectedDeviceResolver();
    private static final Duration CMD_TIMEOUT = Duration.ofSeconds(10);
    private static final Pattern IOS_UDID_PATTERN = Pattern.compile(
            "([0-9A-Fa-f]{8}-[0-9A-Fa-f]{16}|[0-9A-Fa-f]{24,40}|[0-9A-Fa-f]{8}-([0-9A-Fa-f]{4}-){3}[0-9A-Fa-f]{12})"
    );

    public enum Platform {
        ANDROID("android.udid"),
        IOS("ios.udid");

        private final String udidKey;

        Platform(String udidKey) {
            this.udidKey = udidKey;
        }

        public String udidKey() {
            return udidKey;
        }

        public static Platform fromKey(String platformOrKey) {
            if (platformOrKey == null || platformOrKey.isBlank()) {
                return ANDROID;
            }
            String normalized = platformOrKey.trim().toLowerCase(Locale.ROOT);
            if (normalized.startsWith("ios")) {
                return IOS;
            }
            if (normalized.startsWith("android")) {
                return ANDROID;
            }
            throw new IllegalArgumentException("Unsupported platform key: " + platformOrKey);
        }

        public static String getUdid(String platformOrKey) {
            return RESOLVER.getUdid(fromKey(platformOrKey));
        }

        public static String getAppId(String platformOrKey, String udid, String appHint) {
            return RESOLVER.getAppId(fromKey(platformOrKey), udid, appHint);
        }
    }

    public static String getBundleId() {
        return RESOLVER.resolveBundleId("swag");
    }

    public static String getBundleId(String appHint) {
        return RESOLVER.resolveBundleId(appHint);
    }

    public String resolveBundleId(String appHint) {
        String udid = getIosUdid();
        return getIosAppId(udid, appHint);
    }

    public String getUdid(Platform platform) {
        return switch (platform) {
            case ANDROID -> getAndroidUdid();
            case IOS -> getIosUdid();
        };
    }

    public String getAppId(Platform platform, String udid, String appHint) {
        return switch (platform) {
            case ANDROID -> getAndroidAppId(udid, appHint);
            case IOS -> getIosAppId(udid, appHint);
        };
    }

    private String getAndroidUdid() {
        String out = runCommand(List.of("adb", "devices")).orElse("");
        for (String line : out.split("\\R")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("List of devices")) {
                continue;
            }
            String[] parts = trimmed.split("\\s+");
            if (parts.length >= 2 && "device".equals(parts[1])) {
                return parts[0];
            }
        }
        throw new IllegalStateException("No connected Android device found via 'adb devices'.");
    }

    private String getAndroidAppId(String udid, String appHint) {
        if (udid == null || udid.isBlank()) {
            udid = getAndroidUdid();
        }
        String focus = runCommand(List.of("adb", "-s", udid, "shell", "dumpsys", "window", "displays")).orElse("");
        Matcher m = Pattern.compile("mCurrentFocus=Window\\{[^ ]+ [^ ]+ ([^/\\}]+)/").matcher(focus);
        if (m.find()) {
            return m.group(1);
        }

        String filter = (appHint == null || appHint.isBlank()) ? "swag" : appHint.trim().toLowerCase(Locale.ROOT);
        String packages = runCommand(List.of("adb", "-s", udid, "shell", "pm", "list", "packages")).orElse("");
        for (String line : packages.split("\\R")) {
            String pkg = line.replace("package:", "").trim();
            if (pkg.toLowerCase(Locale.ROOT).contains(filter)) {
                return pkg;
            }
        }
        return "";
    }

    private String getIosUdid() {
        List<String> ids = new ArrayList<>();
        runCommand(List.of("idevice_id", "-l")).ifPresent(out -> extractMatches(out, ids));
        runCommand(List.of("xcrun", "simctl", "list", "devices", "booted")).ifPresent(out -> extractMatches(out, ids));
        if (ids.isEmpty()) {
            throw new IllegalStateException("No connected iOS device or booted simulator found.");
        }
        return ids.get(0);
    }

    private String getIosAppId(String udid, String appHint) {
        String filter = (appHint == null || appHint.isBlank()) ? "" : appHint.trim().toLowerCase(Locale.ROOT);
        String simOut = runCommand(List.of("xcrun", "simctl", "listapps", udid)).orElse("");
        if (!simOut.isBlank()) {
            return findBundleId(simOut, filter);
        }
        String devOut = runCommand(List.of("ideviceinstaller", "-u", udid, "-l")).orElse("");
        return findBundleId(devOut, filter);
    }

    private String findBundleId(String rawOutput, String filter) {
        for (String line : rawOutput.split("\\R")) {
            String cleaned = line.replaceAll("[,\"']", "").trim();
            if (!filter.isEmpty() && cleaned.toLowerCase(Locale.ROOT).contains(filter)) {
                Matcher m = Pattern.compile("([a-zA-Z0-9.-]+\\.[a-zA-Z0-9.-]+)").matcher(cleaned);
                if (m.find()) {
                    return m.group(1);
                }
            }
        }
        return "";
    }

    private void extractMatches(String output, List<String> target) {
        Matcher m = IOS_UDID_PATTERN.matcher(output);
        while (m.find()) {
            String id = m.group(1).trim();
            if (!target.contains(id)) {
                target.add(id);
            }
        }
    }

    private Optional<String> runCommand(List<String> cmd) {
        try {
            Process process = new ProcessBuilder(cmd)
                    .redirectErrorStream(true)
                    .start();
            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append('\n');
                }
            }
            boolean finished = process.waitFor(CMD_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return Optional.empty();
            }
            if (process.exitValue() != 0) {
                return Optional.empty();
            }
            return Optional.of(sb.toString().trim());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (Exception e) {
            log.debug("[DEVICE] Command failed: {}", String.join(" ", cmd), e);
            return Optional.empty();
        }
    }
}