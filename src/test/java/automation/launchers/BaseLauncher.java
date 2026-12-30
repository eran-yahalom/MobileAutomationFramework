package automation.launchers;

import automation.device.ConnectedDeviceResolver.Platform;
import automation.device.DeviceContext;
import automation.device.DeviceContextFactory;
import automation.device.DeviceDetailsDto;
import automation.drivers.DriverManager;
import automation.utils.ConfigurationsUtils;
import automation.utils.RetryAnalyzer;
import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.FeatureWrapper;
import io.cucumber.testng.PickleWrapper;
import lombok.extern.log4j.Log4j2;
import org.slf4j.MDC;
import org.testng.SkipException;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Optional;
import org.testng.annotations.Parameters;
import org.testng.annotations.Test;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Objects;

@Log4j2
public class BaseLauncher extends AbstractTestNGCucumberTests {
    static final Path SCREENSHOT_DIR = Paths.get("target/screenshots");
    private static final String MDC_UDID = "udid";
    private static final String MDC_PORT = "systemPort";
    private static final String MDC_SCENARIO = "scenario";

    private String cachedPlatform;
    private Platform cachedPlatformEnum;
    private String cachedUdid;
    private String cachedSystemPort;
    private String cachedWdaLocalPort;
    private String effectivePort;

    @BeforeClass(alwaysRun = true)
    @Parameters({"platformName", "xmlUdid", "xmlSystemPort", "xmlWdaLocalPort"})
    public void cacheDeviceParameters(
            @Optional("") String platformName,
            @Optional("") String xmlUdid,
            @Optional("") String xmlSystemPort,
            @Optional("") String xmlWdaLocalPort
    ) {
        String xmlPlatform = normalize(platformName).toLowerCase(Locale.ROOT);
        this.cachedPlatform = resolveEffectivePlatform(xmlPlatform);
        this.cachedPlatformEnum = toPlatformEnum(this.cachedPlatform);
        DriverManager.setActivePlatform(this.cachedPlatformEnum);

        this.cachedSystemPort = normalize(xmlSystemPort);
        this.cachedWdaLocalPort = normalize(xmlWdaLocalPort);
        this.effectivePort = !this.cachedSystemPort.isBlank()
                ? this.cachedSystemPort
                : this.cachedWdaLocalPort;

        if (!this.effectivePort.isBlank()) {
            DriverManager.setPort(this.cachedPlatformEnum, this.effectivePort);
        }

        this.cachedUdid = resolveEffectiveUdid(this.cachedPlatform, xmlUdid);

        enforcePlatformFilterIfRequested(xmlPlatform);

        log.info(
                "Configuring Class [{}] -> Platform: [{}], UDID: [{}], Port: [{}], WDA: [{}], ThreadId: {}",
                getClass().getSimpleName(),
                this.cachedPlatform,
                this.cachedUdid,
                this.cachedSystemPort,
                this.cachedWdaLocalPort,
                Thread.currentThread().threadId()
        );

        if (!this.cachedUdid.isBlank()) {
            applyDeviceConfig(this.cachedPlatformEnum, this.cachedUdid, this.effectivePort);
            setMdcDeviceContext(this.cachedUdid, this.effectivePort);
        } else {
            log.warn("No UDID resolved for [{}]; relying on existing DriverManager/System config", getClass().getSimpleName());
        }
    }

    @Override
    @Test(
            groups = "cucumber",
            description = "Runs Mobile Cucumber Scenarios",
            dataProvider = "scenarios",
            retryAnalyzer = RetryAnalyzer.class
    )
    public void runScenario(PickleWrapper pickle, FeatureWrapper cucumberFeature) {
        String scenarioName = (pickle != null && pickle.getPickle() != null)
                ? pickle.getPickle().getName()
                : "unknown-scenario";
        String featureName = (cucumberFeature != null)
                ? cucumberFeature.toString()
                : "unknown-feature";

        MDC.put(MDC_SCENARIO, scenarioName);
        ensureThreadDeviceConfig();

        long startTimeMs = System.currentTimeMillis();
        log.info(
                ">>> Starting Scenario: [{}] | Feature: [{}] | UDID: [{}] | Port: [{}] | ThreadId: {}",
                scenarioName,
                featureName,
                DriverManager.getUdid(),
                DriverManager.getPort(),
                Thread.currentThread().threadId()
        );

        try {
            super.runScenario(pickle, cucumberFeature);
            long durationMs = System.currentTimeMillis() - startTimeMs;
            log.info("<<< Scenario PASSED: [{}] in {} ms", scenarioName, durationMs);
        } catch (AssertionError ae) {
            long durationMs = System.currentTimeMillis() - startTimeMs;
            log.error(
                    "!!! Scenario FAILED (AssertionError) after {} ms: [{}] | UDID: [{}] | Message: {}",
                    durationMs,
                    scenarioName,
                    DriverManager.getUdid(),
                    ae.getMessage(),
                    ae
            );
            throw ae;
        } catch (Throwable t) {
            long durationMs = System.currentTimeMillis() - startTimeMs;
            log.error(
                    "!!! Scenario ERROR ({}) after {} ms: [{}] | UDID: [{}] | Message: {}",
                    t.getClass().getSimpleName(),
                    durationMs,
                    scenarioName,
                    DriverManager.getUdid(),
                    t.getMessage(),
                    t
            );
            throw t;
        } finally {
            MDC.remove(MDC_SCENARIO);
        }
    }

    @AfterClass(alwaysRun = true)
    public void afterClass() {
        log.info(
                "--- Finished Launcher Class [{}] -> Cached UDID: [{}], Port: [{}] ---",
                getClass().getSimpleName(),
                this.cachedUdid,
                this.effectivePort
        );
        clearMdcDeviceContext();
        DriverManager.unload();
    }

    private String resolveEffectivePlatform(String xmlPlatform) {
        if (!xmlPlatform.isBlank()) {
            return xmlPlatform;
        }
        String sysPlatform = normalize(System.getProperty("platform")).toLowerCase(Locale.ROOT);
        if (!sysPlatform.isBlank()) {
            return sysPlatform;
        }
        return normalize(ConfigurationsUtils.readGlobalProperty("platform")).toLowerCase(Locale.ROOT);
    }

    private String resolveEffectiveUdid(String platform, String xmlUdid) {
        Platform platformEnum = toPlatformEnum(platform);

        String normalizedXmlUdid = normalize(xmlUdid);
        if (!normalizedXmlUdid.isBlank()) {
            applyDeviceConfig(platformEnum, normalizedXmlUdid, this.effectivePort);
            return normalizedXmlUdid;
        }

        String sysUdid = normalize(System.getProperty("udid"));
        if (!sysUdid.isBlank()) {
            applyDeviceConfig(platformEnum, sysUdid, this.effectivePort);
            return sysUdid;
        }

        String driverUdid = normalize(DriverManager.getUdid(platformEnum));
        if (!driverUdid.isBlank()) {
            return driverUdid;
        }

        try {
            DeviceContext ctx = DeviceContextFactory.getOrResolve(
                    platform,
                    null,
                    this.effectivePort,
                    "swag"
            );
            if (ctx != null && ctx.hasUdid()) {
                String resolvedUdid = normalize(ctx.udid());
                DeviceDetailsDto existing = DriverManager.getDetails(platformEnum);
                DriverManager.setDetails(new DeviceDetailsDto(
                        platformEnum,
                        resolvedUdid,
                        ctx.appId(),
                        !this.effectivePort.isBlank() ? this.effectivePort : ctx.port(),
                        existing != null ? existing.deviceName() : null,
                        existing != null ? existing.osVersion() : null,
                        existing != null ? existing.appActivity() : null,
                        existing != null && existing.emulator()
                ));
                return resolvedUdid;
            }
        } catch (Exception ignored) {
            // Fallback to global.properties below
        }

        String fallbackUdid = resolveFallbackUdidFromGlobalProperties(platform);
        if (!fallbackUdid.isBlank()) {
            applyDeviceConfig(platformEnum, fallbackUdid, this.effectivePort);
        }
        return fallbackUdid;
    }

    private String resolveFallbackUdidFromGlobalProperties(String platform) {
        if ("ios".equalsIgnoreCase(platform)) {
            return normalize(ConfigurationsUtils.readGlobalProperty("ios.udid"));
        }

        boolean realDevice = ConfigurationsUtils.isRealDevice();
        if (!realDevice) {
            String emulatorUdid = normalize(ConfigurationsUtils.readGlobalProperty("android.emulator.udid"));
            if (!emulatorUdid.isBlank()) {
                return emulatorUdid;
            }
        }
        return normalize(ConfigurationsUtils.readGlobalProperty("android.udid"));
    }

    private void enforcePlatformFilterIfRequested(String xmlPlatform) {
        String requestedPlatform = normalize(System.getProperty("platform")).toLowerCase(Locale.ROOT);
        if (requestedPlatform.isBlank() || "all".equals(requestedPlatform)) {
            return;
        }
        String targetPlatform = !xmlPlatform.isBlank() ? xmlPlatform : this.cachedPlatform;
        if (!targetPlatform.isBlank() && !requestedPlatform.equals(targetPlatform)) {
            throw new SkipException(
                    "Skipping [" + getClass().getSimpleName() + "] for platform [" + targetPlatform
                            + "] because -Dplatform=" + requestedPlatform
            );
        }
    }

    private void ensureThreadDeviceConfig() {
        if (this.cachedUdid == null || this.cachedUdid.isBlank()) {
            return;
        }

        Platform platformEnum = this.cachedPlatformEnum != null
                ? this.cachedPlatformEnum
                : toPlatformEnum(this.cachedPlatform);
        DriverManager.setActivePlatform(platformEnum);

        String currentUdid = normalize(DriverManager.getUdid(platformEnum));
        String currentPort = normalize(DriverManager.getPort());
        String expectedPort = normalize(this.effectivePort);

        if (!Objects.equals(currentUdid, this.cachedUdid) || !Objects.equals(currentPort, expectedPort)) {
            log.warn(
                    "[RETRY/THREAD GUARD] Device config mismatch (current={}:{}, expected={}:{}) on ThreadId {}. Re-applying.",
                    currentUdid,
                    currentPort,
                    this.cachedUdid,
                    expectedPort,
                    Thread.currentThread().threadId()
            );
            applyDeviceConfig(platformEnum, this.cachedUdid, expectedPort);
        }
        setMdcDeviceContext(this.cachedUdid, expectedPort);
    }

    private void applyDeviceConfig(Platform platform, String udid, String port) {
        DriverManager.setActivePlatform(platform);
        if (udid != null && !udid.isBlank()) {
            DriverManager.setUdid(platform, udid);
        }
        if (port != null && !port.isBlank()) {
            DriverManager.setPort(platform, port);
        }
    }

    private Platform toPlatformEnum(String platform) {
        return "ios".equalsIgnoreCase(platform) ? Platform.IOS : Platform.ANDROID;
    }

    private void setMdcDeviceContext(String udid, String systemPort) {
        if (udid != null && !udid.isBlank()) {
            MDC.put(MDC_UDID, udid);
        }
        if (systemPort != null && !systemPort.isBlank()) {
            MDC.put(MDC_PORT, systemPort);
        }
    }

    private void clearMdcDeviceContext() {
        MDC.remove(MDC_UDID);
        MDC.remove(MDC_PORT);
        MDC.remove(MDC_SCENARIO);
    }

    private static String normalize(String value) {
        return (value == null) ? "" : value.trim();
    }
}