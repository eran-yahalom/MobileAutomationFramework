package automation.hooks;

import automation.device.ConnectedDeviceResolver.Platform;
import automation.device.DeviceContext;
import automation.device.DeviceContextFactory;
import automation.drivers.DriverManager;
import automation.utils.AllureUtils;
import com.google.inject.Inject;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.InteractsWithApps;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import lombok.extern.log4j.Log4j2;

@Log4j2
public class Hooks {

    private AppiumDriver driver;

    @Inject
    public Hooks(AppiumDriver driver) {
        this.driver = driver;
    }

    @Before
    public void setUp(Scenario scenario) {
        log.info("Starting Scenario [{}]: Appium Driver is initialized and ready.", scenario.getName());
    }

    @After(order = 0)
    public void tearDown(Scenario scenario) {
        AppiumDriver currentDriver = (this.driver != null) ? this.driver : DriverManager.getDriver();
        try {
            if (scenario.isFailed() && currentDriver != null) {
                attachFailureArtifacts(scenario, currentDriver);
            }
            terminateAppIfPossible(currentDriver);
        } finally {
            quitAndRemoveDriver(currentDriver);
        }
    }

    private void attachFailureArtifacts(Scenario scenario, AppiumDriver currentDriver) {
        try {
            String screenshotName = "Failure Screenshot - " + scenario.getName();
            AllureUtils.attachScreenshot(currentDriver, screenshotName);
            AllureUtils.attachPageSource(currentDriver);
            log.info("Successfully attached mobile artifacts to Allure.");
        } catch (Exception e) {
            log.error("Failed to attach artifacts: {}", e.getMessage(), e);
        }
    }

    private void terminateAppIfPossible(AppiumDriver currentDriver) {
        if (currentDriver == null) {
            return;
        }
        try {
            if (currentDriver instanceof InteractsWithApps appDriver) {
                String appId = resolveAppIdForTermination(currentDriver);
                if (appId != null && !appId.isBlank()) {
                    appDriver.terminateApp(appId);
                    log.info("[DRIVER] Terminated app: {}", appId);
                } else {
                    log.warn("[DRIVER] No dynamic appId resolved; skipping terminateApp.");
                }
            }
        } catch (Exception e) {
            log.warn("[DRIVER] Could not terminate app cleanly: {}", e.getMessage());
        }
    }

    private String resolveAppIdForTermination(AppiumDriver currentDriver) {
        boolean isIos = isIosDriver(currentDriver);
        Platform platformEnum = isIos ? Platform.IOS : Platform.ANDROID;
        DriverManager.setActivePlatform(platformEnum);

        String platformHint = isIos ? "ios" : "android";
        String systemOverride = isIos
                ? System.getProperty("ios.bundle.id")
                : System.getProperty("android.app.package");

        if (systemOverride != null && !systemOverride.isBlank()) {
            return systemOverride.trim();
        }

        String port = DriverManager.getPort();
        DeviceContext context = DeviceContextFactory.getOrResolve(
                platformHint,
                DriverManager.getUdid(platformEnum),
                port,
                "swag"
        );
        return (context != null && context.hasAppId()) ? context.appId() : DriverManager.getAppId(platformEnum);
    }

    private boolean isIosDriver(AppiumDriver currentDriver) {
        Object platformName = currentDriver.getCapabilities().getCapability("platformName");
        return platformName != null && platformName.toString().equalsIgnoreCase("iOS");
    }

    private void quitAndRemoveDriver(AppiumDriver currentDriver) {
        if (currentDriver != null) {
            try {
                log.info("[DRIVER] Actively quitting current session to free system ports...");
                currentDriver.quit();
            } catch (Exception e) {
                log.error("Failed to perform driver.quit(): {}", e.getMessage(), e);
            }
        }

        this.driver = null;
        DriverManager.setDriver(null);
        log.info("[DRIVER] Dead driver cleared via DriverManager.setDriver(null).");
    }
}