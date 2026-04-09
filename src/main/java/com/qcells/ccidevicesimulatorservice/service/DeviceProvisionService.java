package com.qcells.ccidevicesimulatorservice.service;

import com.microsoft.azure.sdk.iot.provisioning.device.ProvisioningDeviceClient;
import com.microsoft.azure.sdk.iot.provisioning.device.ProvisioningDeviceClientRegistrationResult;
import com.microsoft.azure.sdk.iot.provisioning.device.ProvisioningDeviceClientTransportProtocol;
import com.microsoft.azure.sdk.iot.provisioning.security.SecurityProviderSymmetricKey;
import com.qcells.ccidevicesimulatorservice.config.DeviceSimulatorProperties;
import com.qcells.ccidevicesimulatorservice.dto.ProvisionResult;
import com.qcells.ccidevicesimulatorservice.utils.logger.AppLogger;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

@Service
@Log4j2
@RequiredArgsConstructor
public class DeviceProvisionService {

    private final DeviceSimulatorProperties properties;

    public ProvisionResult provisionDevice(String deviceKey) {
        var methodName = "provisionDevice";

        try {
            if (deviceKey == null || deviceKey.isBlank()) {
                throw new IllegalArgumentException("deviceKey must not be blank");
            }

            SecurityProviderSymmetricKey securityProvider = new SecurityProviderSymmetricKey(
                    deviceKey,
                    deviceKey,
                    properties.getDps().getRegistrationId()
            );

            ProvisioningDeviceClient provisioningDeviceClient = ProvisioningDeviceClient.create(
                    properties.getDps().getProvisioningHost(),
                    properties.getDps().getIdScope(),
                    ProvisioningDeviceClientTransportProtocol.AMQPS,
                    securityProvider
            );

            CountDownLatch latch = new CountDownLatch(1);
            AtomicReference<ProvisioningDeviceClientRegistrationResult> resultRef = new AtomicReference<>();
            AtomicReference<Exception> errorRef = new AtomicReference<>();

            provisioningDeviceClient.registerDevice((result, exception, context) -> {
                if (exception != null) {
                    errorRef.set(exception);
                } else {
                    resultRef.set(result);
                }
                latch.countDown();
            }, null);

            latch.await();

            if (errorRef.get() != null) {
                throw new RuntimeException("Provisioning failed", errorRef.get());
            }

            ProvisioningDeviceClientRegistrationResult result = resultRef.get();
            if (result == null) {
                throw new RuntimeException("Provisioning result is null");
            }

            String assignedHub = result.getIothubUri();
            String deviceId = result.getDeviceId();

            log.info(AppLogger.quickLog(methodName,
                    "Device provisioned. registrationId: %s, assignedHub: %s, deviceId: %s"
                            .formatted(properties.getDps().getRegistrationId(), assignedHub, deviceId)));

            return new ProvisionResult(assignedHub, deviceId);
        } catch (Exception e) {
            log.error(AppLogger.quickLog(methodName,
                    "Failed to provision device. registrationId: %s"
                            .formatted(properties.getDps().getRegistrationId())), e);
            throw new RuntimeException(e);
        }
    }
}