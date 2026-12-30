package automation.di;

import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public final class AppiumServerStarter {
    private static final ConcurrentHashMap<Integer, Object> PORT_LOCKS = new ConcurrentHashMap<>();

    private AppiumServerStarter() {}

    public static void ensureServerRunning(int port) {
        String baseUrl = "http://127.0.0.1:" + port;
        Object lock = PORT_LOCKS.computeIfAbsent(port, k -> new Object());

        synchronized (lock) {
            if (isHealthy(baseUrl)) {
                return;
            }
            startAppium(port, "/tmp/appium-" + port + ".log");
            waitUntilHealthy(baseUrl, 30);
        }
    }

    private static boolean isHealthy(String baseUrl) {
        try {
            HttpURLConnection conn = (HttpURLConnection) URI.create(baseUrl + "/status").toURL().openConnection();
            conn.setConnectTimeout(1000);
            conn.setReadTimeout(1000);
            return conn.getResponseCode() == 200;
        } catch (IOException e) {
            return false;
        }
    }

    private static void startAppium(int port, String logPath) {
        String appiumBin = resolveAppiumBinary();
        try {
            ProcessBuilder pb = new ProcessBuilder(
                    appiumBin, "--address", "127.0.0.1", "--port", String.valueOf(port), "--relaxed-security"
            );
            pb.redirectOutput(new File(logPath));
            pb.redirectErrorStream(true);
            pb.start();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to start Appium on port " + port + " using " + appiumBin, e);
        }
    }

    private static String resolveAppiumBinary() {
        for (String candidate : List.of("/opt/homebrew/bin/appium", "/usr/local/bin/appium", "appium")) {
            if ("appium".equals(candidate) || new File(candidate).exists()) {
                return candidate;
            }
        }
        return "appium";
    }

    private static void waitUntilHealthy(String baseUrl, int seconds) {
        long deadline = System.currentTimeMillis() + seconds * 1000L;
        while (System.currentTimeMillis() < deadline) {
            if (isHealthy(baseUrl)) {
                return;
            }
            try {
                TimeUnit.SECONDS.sleep(1);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        throw new IllegalStateException("Appium did not become healthy at " + baseUrl);
    }
}