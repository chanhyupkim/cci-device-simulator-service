package com.qcells.ccidevicesimulatorservice.service;

import com.microsoft.azure.sdk.iot.device.Message;
import com.qcells.ccidevicesimulatorservice.dto.DeviceConnectionState;
import com.qcells.ccidevicesimulatorservice.utils.logger.AppLogger;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import static com.qcells.ccidevicesimulatorservice.utils.ObjectMapperProvider.getObjectMapper;

@Service
@Log4j2
public class TelemetrySendService {

    public void sendTelemetry(DeviceConnectionState state) {
        var methodName = "sendTelemetry";

        if (state == null || state.getClient() == null) {
            return;
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("deviceId", state.getDeviceId());
        payload.put("timestamp", Instant.now().getEpochSecond());
        payload.put("msg", "simple telemetry");

        try {
            String body = getObjectMapper().writeValueAsString(payload);
            Message message = new Message(body);

            state.getLock().lock();
            try {
                if (state.getClient() == null) {
                    return;
                }

                state.getClient().sendEventAsync(message, (sentMessage, exception, context) -> {
                    var callbackMethodName = "sendEventAsyncCallback";

                    if (exception != null) {
                        log.error(AppLogger.quickLog(callbackMethodName,
                                "Failed to send telemetry. deviceId: %s"
                                        .formatted(state.getDeviceId())), exception);
                        return;
                    }

                    log.info(AppLogger.quickLog(callbackMethodName,
                            "Telemetry send callback received. deviceId: %s, messageId: %s"
                                    .formatted(state.getDeviceId(), sentMessage.getMessageId())));
                }, null);
            } finally {
                state.getLock().unlock();
            }

            log.info(AppLogger.quickLog(methodName,
                    "Telemetry sent. deviceId: %s, body: %s"
                            .formatted(state.getDeviceId(), body)));
        } catch (Exception e) {
            log.error(AppLogger.quickLog(methodName,
                    "Failed to send telemetry. deviceId: %s"
                            .formatted(state.getDeviceId())), e);
        }
    }
}