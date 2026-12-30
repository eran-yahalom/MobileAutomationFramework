package automation.drivers;

import automation.device.ConnectedDeviceResolver.Platform;
import automation.device.DeviceDetailsDto;
import io.appium.java_client.AppiumDriver;
import lombok.extern.log4j.Log4j2;

import java.util.EnumMap;
import java.util.Map;

@Log4j2
public final class DriverManager {

    private static final ThreadLocal<AppiumDriver> DRIVER = new ThreadLocal<>();
    private static final ThreadLocal<Platform> ACTIVE_PLATFORM = new ThreadLocal<>();
    private static final ThreadLocal <Map<Platform, DeviceDetailsDto>> DETAILS =
            ThreadLocal.withInitial(() -> new EnumMap<>(Platform.class));

    private DriverManager() {}

    public static void setActivePlatform(Platform platform) {
        if (platform == null) {
            ACTIVE_PLATFORM.remove();
            return;
        }
        ACTIVE_PLATFORM.set(platform);
    }

    public static Platform getActivePlatform() {
        Platform p = ACTIVE_PLATFORM.get();
        if (p != null) {
            return p;
        }
        AppiumDriver d = DRIVER.get();
        if (d != null) {
            Object platformName = d.getCapabilities().getCapability("platformName");
            if (platformName != null && platformName.toString().equalsIgnoreCase("iOS")) {
                return Platform.IOS;
            }
        }
        return Platform.ANDROID;
    }

    public static void setDetails(DeviceDetailsDto dto) {
        if (dto == null) {
            return;
        }
        Platform target = dto.platform() != null ? dto.platform() : getActivePlatform();
        ACTIVE_PLATFORM.set(target);
        DETAILS.get().put(target, dto);
    }

    public static DeviceDetailsDto getDetails() {
        return getDetails(getActivePlatform());
    }

    public static DeviceDetailsDto getDetails(Platform platform) {
        return DETAILS.get().get(platform);
    }

    public static void setUdid(String udid) {
        setUdid(getActivePlatform(), udid);
    }

    public static void setUdid(Platform platform, String udid) {
        update(platform, current -> current.withUdid(udid));
    }

    public static String getUdid() {
        return getUdid(getActivePlatform());
    }

    public static String getUdid(Platform platform) {
        DeviceDetailsDto dto = getDetails(platform);
        return dto != null ? dto.udid() : null;
    }

    public static void setAppId(String appId) {
        setAppId(getActivePlatform(), appId);
    }

    public static void setAppId(Platform platform, String appId) {
        update(platform, current -> current.withAppId(appId));
    }

    public static String getAppId() {
        return getAppId(getActivePlatform());
    }

    public static String getAppId(Platform platform) {
        DeviceDetailsDto dto = getDetails(platform);
        return dto != null ? dto.appId() : null;
    }

    public static void setPort(String port) {
        setPort(getActivePlatform(), port);
    }

    public static void setPort(Platform platform, String port) {
        update(platform, current -> current.withPort(port));
    }

    public static String getPort() {
        DeviceDetailsDto dto = getDetails(getActivePlatform());
        return dto != null ? dto.port() : null;
    }

    public static AppiumDriver getDriver() {
        return DRIVER.get();
    }

    public static void setDriver(AppiumDriver driver) {
        if (driver == null) {
            DRIVER.remove();
            return;
        }
        DRIVER.set(driver);
    }

    public static void clearPlatformDetails(Platform platform) {
        DETAILS.get().remove(platform);
    }

    public static void unload() {
        DRIVER.remove();
        ACTIVE_PLATFORM.remove();
        DETAILS.remove();
    }

    private static void update(Platform platform, java.util.function.UnaryOperator<DeviceDetailsDto> fn) {
        Map<Platform, DeviceDetailsDto> map = DETAILS.get();
        DeviceDetailsDto current = map.getOrDefault(
                platform,
                new DeviceDetailsDto(platform, null, null, null, null, null, null, false)
        );
        map.put(platform, fn.apply(current));
    }
}