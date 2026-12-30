package automation.device;

import automation.drivers.DriverManager;
import lombok.extern.log4j.Log4j2;

@Log4j2
public final class DeviceContextFactory {

    private static final ConnectedDeviceResolver RESOLVER = new ConnectedDeviceResolver();

    private DeviceContextFactory() {}

    public static DeviceContext getOrResolve(String platformHint, String udidHint, String portHint, String appHint) {
        ConnectedDeviceResolver.Platform platform = resolvePlatform(platformHint, null);
        DeviceDetailsDto existingDto = DriverManager.getDetails(platform);

        DeviceContext existing = toContext(existingDto);
        if (existing != null && existing.hasUdid() && existing.hasAppId()) {
            return existing;
        }

        platform = resolvePlatform(platformHint, existing);

        String udid = firstNonBlank(
                udidHint,
                System.getProperty("udid"),
                existing != null ? existing.udid() : null,
                safeResolveUdid(platform)
        );

        String appId = firstNonBlank(
                System.getProperty("app.id"),
                existing != null ? existing.appId() : null,
                safeResolveAppId(platform, udid, firstNonBlank(appHint, "swag"))
        );

        String port = firstNonBlank(
                portHint,
                DriverManager.getPort(),
                existing != null ? existing.port() : null
        );

        DeviceDetailsDto updatedDto = new DeviceDetailsDto(
                platform,
                udid,
                appId,
                port,
                existingDto != null ? existingDto.deviceName() : null,
                existingDto != null ? existingDto.osVersion() : null,
                existingDto != null ? existingDto.appActivity() : null,
                existingDto != null && existingDto.emulator()
        );
        DriverManager.setDetails(updatedDto);

        DeviceContext context = new DeviceContext(platform, udid, appId, port);
        log.info("[DEVICE_CTX] Resolved -> platform={}, udid={}, appId={}, port={}",
                platform, udid, appId, port);
        return context;
    }

    private static DeviceContext toContext(DeviceDetailsDto dto) {
        if (dto == null) {
            return null;
        }
        return new DeviceContext(dto.platform(), dto.udid(), dto.appId(), dto.port());
    }

    private static String safeResolveUdid(ConnectedDeviceResolver.Platform platform) {
        try {
            return RESOLVER.getUdid(platform);
        } catch (Exception e) {
            log.debug("[DEVICE_CTX] Could not resolve UDID for {}", platform, e);
            return "";
        }
    }

    private static String safeResolveAppId(ConnectedDeviceResolver.Platform platform, String udid, String appHint) {
        try {
            return RESOLVER.getAppId(platform, udid, appHint);
        } catch (Exception e) {
            log.debug("[DEVICE_CTX] Could not resolve appId for {} ({})", platform, udid, e);
            return "";
        }
    }

    private static ConnectedDeviceResolver.Platform resolvePlatform(String platformHint, DeviceContext existing) {
        ConnectedDeviceResolver.Platform active = DriverManager.getActivePlatform();
        String raw = firstNonBlank(
                platformHint,
                System.getProperty("platform"),
                active != null ? active.name() : null,
                existing != null && existing.platform() != null ? existing.platform().name() : null,
                "android"
        );
        return ConnectedDeviceResolver.Platform.fromKey(raw);
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return "";
    }
}