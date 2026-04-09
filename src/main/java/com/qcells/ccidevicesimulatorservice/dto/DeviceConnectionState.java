package com.qcells.ccidevicesimulatorservice.dto;

import com.microsoft.azure.sdk.iot.device.DeviceClient;
import lombok.Getter;
import lombok.Setter;

import java.util.concurrent.locks.ReentrantLock;

@Getter
@Setter
public class DeviceConnectionState {
    private String hub;
    private String deviceId;
    private String deviceKey;
    private DeviceClient client;
    private long sasExpiryEpochSeconds;
    private final ReentrantLock lock = new ReentrantLock();
}