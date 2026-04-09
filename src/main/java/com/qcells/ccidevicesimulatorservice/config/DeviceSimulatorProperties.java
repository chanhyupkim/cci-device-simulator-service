package com.qcells.ccidevicesimulatorservice.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "simulator")
public class DeviceSimulatorProperties {

    private Dps dps;
    private Sas sas;
    private Telemetry telemetry;

    @Getter
    @Setter
    public static class Dps {
        private String idScope;
        private String groupKey;
        private String provisioningHost;
        private String registrationId;
    }

    @Getter
    @Setter
    public static class Sas {
        private long lifetimeSeconds;
        private long renewMarginSeconds;
    }

    @Getter
    @Setter
    public static class Telemetry {
        private long intervalSeconds;
    }
}