package com.qcells.ccidevicesimulatorservice.service;

import com.microsoft.azure.sdk.iot.device.IotHubMessageResult;
import com.microsoft.azure.sdk.iot.device.Message;
import com.qcells.ccidevicesimulatorservice.utils.logger.AppLogger;
import lombok.extern.log4j.Log4j2;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
@Log4j2
public class MessageReceiveService {

    public IotHubMessageResult handleMessage(String deviceId, Message message) {
        var methodName = "handleMessage";

        String body = new String(message.getBytes(), StandardCharsets.UTF_8);

        log.info(AppLogger.quickLog(methodName,
                "Received C2D message. deviceId: %s, body: %s"
                        .formatted(deviceId, body)));

        return IotHubMessageResult.COMPLETE;
    }
}