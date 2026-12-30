package automation.step_definitions;

import automation.components.DeviceActionsComponent;
import automation.components.QuickSettingsCurtain;
import automation.utils.DeviceActionsUtils;
import com.google.inject.Inject;
import com.google.inject.Provider;
import io.cucumber.guice.ScenarioScoped;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.testng.Assert;

@ScenarioScoped
public class DeviceActionsStepDefinition {

    private final Provider<QuickSettingsCurtain> quickSettingsCurtainProvider;
    private final Provider<DeviceActionsComponent> deviceActionsComponentProvider;

    @Inject
    public DeviceActionsStepDefinition(Provider<QuickSettingsCurtain> quickSettingsCurtainProvider, Provider<DeviceActionsComponent> deviceActionsComponentProvider) {
        this.quickSettingsCurtainProvider = quickSettingsCurtainProvider;
        this.deviceActionsComponentProvider = deviceActionsComponentProvider;
    }

    @When("user turns Wi-Fi {word}")
    public void userTurnsWifi(String state) {
        Assert.assertTrue(quickSettingsCurtainProvider.get().setWifi(quickSettingsCurtainProvider.get().parseState(state)));
    }

    @Then("Wi-Fi should be {word}")
    public void wifiShouldBe(String state) {
        boolean expected = quickSettingsCurtainProvider.get().parseState(state);
        Assert.assertEquals(quickSettingsCurtainProvider.get().isWifiEnabled(), expected, "Unexpected wi-fi state");
    }

    @When("user turns Bluetooth {word}")
    public void userTurnsBluetooth(String state) {
        Assert.assertTrue(quickSettingsCurtainProvider.get().setBluetooth(quickSettingsCurtainProvider.get().parseState(state)));
    }

    @Then("Bluetooth should be {word}")
    public void bluetoothShouldBe(String state) {
        boolean expected = quickSettingsCurtainProvider.get().parseState(state);
        Assert.assertEquals(quickSettingsCurtainProvider.get().isBluetoothEnabled(), expected, "Unexpected bluetooth state");
    }

    @When("user turns airplane mode {word}")
    public void userTurnsAirPlaneMode(String state) {
        Assert.assertTrue(quickSettingsCurtainProvider.get().setAirplaneMode(quickSettingsCurtainProvider.get().parseState(state)));
    }

    @Then("airplane mode should be {word}")
    public void airPlaneModeShouldBe(String state) {
        boolean expected = quickSettingsCurtainProvider.get().parseState(state);
        Assert.assertEquals(quickSettingsCurtainProvider.get().isAirplaneModeEnabled(), expected, "Unexpected airplane mode state");
    }

    @And("user locks the device screen for {long} seconds")
    public void lockDeviceScreen(long seconds) {
        Assert.assertTrue(deviceActionsComponentProvider.get().lockDeviceScreenForXSeconds(seconds));
    }

    @And("user sends app to background for {int} seconds")
    public void sendAppToBackGround(int sec) {
        Assert.assertTrue(deviceActionsComponentProvider.get().sendAppToBackGround(sec));
    }


    @And("user clear and relaunches app again")
    public void clearAndRelaunchApp() {
        Assert.assertTrue(deviceActionsComponentProvider.get().closeAndRelaunchApp());
    }
//    private boolean parseState(String state) {
//        return switch (state.toLowerCase(Locale.ROOT)) {
//            case "on", "enabled" -> true;
//            case "off", "disabled" -> false;
//            default -> throw new IllegalArgumentException("Unsupported state: " + state);
//        };
//    }
}