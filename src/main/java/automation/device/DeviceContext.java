package automation.device;

public record DeviceContext(
        ConnectedDeviceResolver.Platform platform,
        String udid,
        String appId,
        String port
) {
    public boolean hasUdid() {
        return udid != null && !udid.isBlank();
    }

    public boolean hasAppId() {
        return appId != null && !appId.isBlank();
    }

    public boolean hasPort() {
        return port != null && !port.isBlank();
    }
}