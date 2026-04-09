package com.qcells.ccidevicesimulatorservice.utils;

import lombok.Getter;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

public class SasTokenUtils {

    @Getter
    public static class SasTokenResult {
        private final String token;
        private final long expiryEpochSeconds;

        public SasTokenResult(String token, long expiryEpochSeconds) {
            this.token = token;
            this.expiryEpochSeconds = expiryEpochSeconds;
        }
    }

    public static String deriveDeviceKey(String groupKey, String registrationId) {
        try {
            byte[] decodedKey = Base64.getDecoder().decode(groupKey);

            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(decodedKey, "HmacSHA256"));

            byte[] digest = mac.doFinal(registrationId.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (Exception e) {
            throw new RuntimeException("Failed to derive device key", e);
        }
    }

    public static SasTokenResult generateSasToken(String host, String deviceId, String deviceKey, long lifetimeSeconds) {
        try {
            String resourceUri = host + "/devices/" + deviceId;
            long expiry = Instant.now().getEpochSecond() + lifetimeSeconds;

            byte[] decodedDeviceKey = Base64.getDecoder().decode(deviceKey);

            String stringToSign = resourceUri + "\n" + expiry;

            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(decodedDeviceKey, "HmacSHA256"));

            byte[] signatureBytes = mac.doFinal(stringToSign.getBytes(StandardCharsets.UTF_8));
            String signature = Base64.getEncoder().encodeToString(signatureBytes);
            String encodedSignature = URLEncoder.encode(signature, StandardCharsets.UTF_8);

            String token = "SharedAccessSignature sr=%s&sig=%s&se=%s"
                    .formatted(resourceUri, encodedSignature, expiry);

            return new SasTokenResult(token, expiry);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate SAS token", e);
        }
    }
}