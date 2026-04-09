package com.qcells.ccidevicesimulatorservice.service;

import com.microsoft.azure.sdk.iot.device.DeviceClient;
import com.microsoft.azure.sdk.iot.device.IotHubClientProtocol;
import com.qcells.ccidevicesimulatorservice.config.DeviceSimulatorProperties;
import com.qcells.ccidevicesimulatorservice.dto.DeviceConnectionState;
import com.qcells.ccidevicesimulatorservice.utils.SasTokenUtils;
import com.qcells.ccidevicesimulatorservice.utils.logger.AppLogger;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@Log4j2
@RequiredArgsConstructor
public class ConnectionManagerService {

    private final DeviceSimulatorProperties properties;
    private final MessageReceiveService messageReceiveService;

    public void connect(DeviceConnectionState state) {
        var methodName = "connect";

        if (state == null) {
            throw new IllegalArgumentException("state must not be null");
        }

        state.getLock().lock();
        try {
            SasTokenUtils.SasTokenResult sasTokenResult = SasTokenUtils.generateSasToken(
                    state.getHub(),
                    state.getDeviceId(),
                    state.getDeviceKey(),
                    properties.getSas().getLifetimeSeconds()
            );

            DeviceClient client = createClient(
                    state.getHub(),
                    state.getDeviceId(),
                    sasTokenResult.getToken()
            );

            state.setClient(client);
            state.setSasExpiryEpochSeconds(sasTokenResult.getExpiryEpochSeconds());

            log.info(AppLogger.quickLog(methodName,
                    "Device connected. deviceId: %s, hub: %s"
                            .formatted(state.getDeviceId(), state.getHub())));
        } catch (Exception e) {
            log.error(AppLogger.quickLog(methodName,
                    "Failed to connect device. deviceId: %s"
                            .formatted(state.getDeviceId())), e);
            throw new RuntimeException(e);
        } finally {
            state.getLock().unlock();
        }
    }

    public void renewIfNeeded(DeviceConnectionState state) {
        var methodName = "renewIfNeeded";

        if (state == null || state.getClient() == null) {
            return;
        }

        long now = Instant.now().getEpochSecond();
        long renewAt = state.getSasExpiryEpochSeconds() - properties.getSas().getRenewMarginSeconds();

        if (now <= renewAt) {
            return;
        }

        state.getLock().lock();
        try {
            log.info(AppLogger.quickLog(methodName,
                    "SAS renewing. deviceId: %s"
                            .formatted(state.getDeviceId())));

            if (state.getClient() != null) {
                state.getClient().close();
            }

            SasTokenUtils.SasTokenResult sasTokenResult = SasTokenUtils.generateSasToken(
                    state.getHub(),
                    state.getDeviceId(),
                    state.getDeviceKey(),
                    properties.getSas().getLifetimeSeconds()
            );

            DeviceClient newClient = createClient(
                    state.getHub(),
                    state.getDeviceId(),
                    sasTokenResult.getToken()
            );

            state.setClient(newClient);
            state.setSasExpiryEpochSeconds(sasTokenResult.getExpiryEpochSeconds());

            log.info(AppLogger.quickLog(methodName,
                    "SAS renewed and reconnected. deviceId: %s"
                            .formatted(state.getDeviceId())));
        } catch (Exception e) {
            log.error(AppLogger.quickLog(methodName,
                    "Failed to renew SAS. deviceId: %s"
                            .formatted(state.getDeviceId())), e);
        } finally {
            state.getLock().unlock();
        }
    }

    public void close(DeviceConnectionState state) {
        var methodName = "close";

        if (state == null) {
            return;
        }

        state.getLock().lock();
        try {
            if (state.getClient() != null) {
                state.getClient().close();
                state.setClient(null);
            }

            log.info(AppLogger.quickLog(methodName,
                    "Device client closed. deviceId: %s"
                            .formatted(state.getDeviceId())));
        } catch (Exception e) {
            log.warn(AppLogger.quickLog(methodName,
                    "Failed to close device client. deviceId: %s"
                            .formatted(state.getDeviceId())), e);
        } finally {
            state.getLock().unlock();
        }
    }

    private DeviceClient createClient(String hub, String deviceId, String sasToken) throws Exception {
        var methodName = "createClient";

        String connectionString = "HostName=%s;DeviceId=%s;SharedAccessSignature=%s"
                .formatted(hub, deviceId, sasToken);

        DeviceClient client = new DeviceClient(connectionString, IotHubClientProtocol.MQTT);
        client.open(false);

        client.setMessageCallback((message, context) ->
                messageReceiveService.handleMessage(deviceId, message), null);

        log.info(AppLogger.quickLog(methodName,
                "Device client connected. deviceId: %s, hub: %s"
                        .formatted(deviceId, hub)));

        return client;
    }
}