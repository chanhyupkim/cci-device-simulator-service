package com.qcells.ccidevicesimulatorservice.service;

import com.qcells.ccidevicesimulatorservice.config.DeviceSimulatorProperties;
import com.qcells.ccidevicesimulatorservice.dto.DeviceConnectionState;
import com.qcells.ccidevicesimulatorservice.dto.ProvisionResult;
import com.qcells.ccidevicesimulatorservice.utils.SasTokenUtils;
import com.qcells.ccidevicesimulatorservice.utils.logger.AppLogger;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
@Log4j2
@RequiredArgsConstructor
public class DeviceSimulatorService {

    private final DeviceSimulatorProperties properties;
    private final DeviceProvisionService deviceProvisionService;
    private final ConnectionManagerService connectionManagerService;
    private final TelemetrySendService telemetrySendService;

    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

    private DeviceConnectionState state;

    @PostConstruct
    public void start() {
        var methodName = "start";

        try {
            String registrationId = properties.getDps().getRegistrationId();
            String groupKey = properties.getDps().getGroupKey();

            String deviceKey = SasTokenUtils.deriveDeviceKey(groupKey, registrationId);
            ProvisionResult provisionResult = deviceProvisionService.provisionDevice(deviceKey);

            state = new DeviceConnectionState();
            state.setHub(provisionResult.getAssignedHub());
            state.setDeviceId(provisionResult.getDeviceId());
            state.setDeviceKey(deviceKey);

            connectionManagerService.connect(state);

            scheduler.scheduleWithFixedDelay(
                    () -> telemetrySendService.sendTelemetry(state),
                    0,
                    properties.getTelemetry().getIntervalSeconds(),
                    TimeUnit.SECONDS
            );

            scheduler.scheduleWithFixedDelay(
                    () -> connectionManagerService.renewIfNeeded(state),
                    5,
                    5,
                    TimeUnit.SECONDS
            );

            log.info(AppLogger.quickLog(methodName,
                    "Device simulator started. registrationId: %s, assignedHub: %s, deviceId: %s"
                            .formatted(registrationId, state.getHub(), state.getDeviceId())));
        } catch (Exception e) {
            log.error(AppLogger.quickLog(methodName,
                    "Failed to start device simulator. registrationId: %s"
                            .formatted(properties.getDps().getRegistrationId())), e);
            throw new RuntimeException(e);
        }
    }

    @PreDestroy
    public void stop() {
        var methodName = "stop";

        try {
            connectionManagerService.close(state);
        } catch (Exception e) {
            log.warn(AppLogger.quickLog(methodName,
                    "Failed to stop simulator. registrationId: %s"
                            .formatted(properties.getDps().getRegistrationId())), e);
        }

        scheduler.shutdownNow();

        log.info(AppLogger.quickLog(methodName,
                "Device simulator stopped. registrationId: %s"
                        .formatted(properties.getDps().getRegistrationId())));
    }
}