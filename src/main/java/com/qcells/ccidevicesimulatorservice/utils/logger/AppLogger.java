package com.qcells.ccidevicesimulatorservice.utils.logger;

import org.apache.logging.log4j.message.StringMapMessage;

public class AppLogger {

    public static StringMapMessage quickLog(String functionName, Object msg) {
        return new StringMapMessage()
                .with("functionName", functionName)
                .with("log", String.valueOf(msg));
    }

    public static StringMapMessage quickLog(String functionName, String siteId, String deviceId, Object msg) {
        StringMapMessage message = new StringMapMessage()
                .with("functionName", functionName);
        if (siteId != null) {
            message.with("siteId", siteId);
        }
        if (deviceId != null) {
            message.with("deviceId", deviceId);
        }
        return message.with("log", String.valueOf(msg));
    }

    public static StringMapMessage quickControllerLog(String functionName, String query, String header, String body, String siteId, String deviceId, Object msg) {
        StringMapMessage message = new StringMapMessage()
                .with("functionName", functionName)
                .with("query", query)
                .with("header", header)
                .with("body", body);
        if (siteId != null) {
            message.with("siteId", siteId);
        }
        if (deviceId != null) {
            message.with("deviceId", deviceId);
        }
        return message.with("log", String.valueOf(msg));
    }
}
