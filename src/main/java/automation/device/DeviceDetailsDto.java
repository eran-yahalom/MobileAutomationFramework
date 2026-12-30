package automation.device;

import automation.device.ConnectedDeviceResolver.Platform;

public record DeviceDetailsDto(
        Platform platform,
        String udid,
        String appId,          // packageName באנדרואיד, bundleId ב-iOS
        String port,           // systemPort באנדרואיד, wdaLocalPort ב-iOS
        String deviceName,
        String osVersion,
        String appActivity,    // רלוונטי בעיקר ל-Android
        boolean emulator
) {
    public DeviceDetailsDto withUdid(String newUdid) {
        return new DeviceDetailsDto(platform, newUdid, appId, port, deviceName, osVersion, appActivity, emulator);
    }

    public DeviceDetailsDto withAppId(String newAppId) {
        return new DeviceDetailsDto(platform, udid, newAppId, port, deviceName, osVersion, appActivity, emulator);
    }

    public DeviceDetailsDto withPort(String newPort) {
        return new DeviceDetailsDto(platform, udid, appId, newPort, deviceName, osVersion, appActivity, emulator);
    }
}