package automation.launchers;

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
        this.cachedUdid = resolveEffectiveUdid(this.cachedPlatform, xmlUdid);
        this.cachedSystemPort = normalize(xmlSystemPort);
        this.cachedWdaLocalPort = normalize(xmlWdaLocalPort);
        this.effectivePort = !this.cachedSystemPort.isBlank()
                ? this.cachedSystemPort
                : this.cachedWdaLocalPort;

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
            DriverManager.setDeviceConfig(this.cachedUdid, this.effectivePort);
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
                DriverManager.getSystemPort(),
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
        DriverManager.clearDeviceConfig();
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
        String xmlNorm = normalize(xmlUdid);
        if (!xmlNorm.isBlank()) {
            return xmlNorm;
        }
        String sysUdid = normalize(System.getProperty("udid"));
        if (!sysUdid.isBlank()) {
            return sysUdid;
        }
        String key = "ios".equals(platform) ? "ios.udid" : "android.udid";
        return normalize(ConfigurationsUtils.readGlobalProperty(key));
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

        String currentUdid = normalize(DriverManager.getUdid());
        String currentPort = normalize(DriverManager.getSystemPort());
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
            DriverManager.setDeviceConfig(this.cachedUdid, expectedPort);
        }
        setMdcDeviceContext(this.cachedUdid, expectedPort);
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