package com.qcells.ccidevicesimulatorservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ProvisionResult {
    private String assignedHub;
    private String deviceId;
}