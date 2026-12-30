package automation.components;

import automation.drivers.DriverManager;
import automation.utils.DeviceActionsUtils;
import com.google.inject.Inject;
import io.appium.java_client.AppiumDriver;
import io.cucumber.guice.ScenarioScoped;
import lombok.extern.log4j.Log4j2;

import java.util.Objects;

@Log4j2
@ScenarioScoped
public class DeviceActionsComponent {

    private final AppiumDriver driver;

    @Inject
    public DeviceActionsComponent(AppiumDriver driver) {
        this.driver = Objects.requireNonNull(driver, "AppiumDriver must not be null");
    }

    public boolean lockDeviceScreenForXSeconds(long seconds) {
        return DeviceActionsUtils.lockScreenForXSeconds(driver, seconds);
    }

    public boolean sendAppToBackGround(int sec) {
        return DeviceActionsUtils.runAppInBackground(driver, sec);
    }

    public boolean closeAndRelaunchApp() {
        return DeviceActionsUtils.clearAndRelaunchApp(driver, DriverManager.getAppId());
    }
}
