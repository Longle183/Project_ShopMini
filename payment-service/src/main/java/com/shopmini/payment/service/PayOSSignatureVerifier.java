package com.shopmini.payment.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Component
public class PayOSSignatureVerifier {

    private static final String HMAC_SHA256 = "HmacSHA256";

    private final String checksumKey;

    public PayOSSignatureVerifier(
            @Value("${app.payos.checksum-key:dev-payos-checksum-key}") String checksumKey
    ) {
        this.checksumKey = checksumKey;
    }

    public String computeSignature(Map<String, Object> data) {
        if (data == null || data.isEmpty()) {
            return "";
        }
        TreeMap<String, Object> sorted = new TreeMap<>(data);
        String canonical = sorted.entrySet().stream()
                .filter(entry -> entry.getValue() != null)
                .map(entry -> entry.getKey() + "=" + formatValue(entry.getValue()))
                .collect(Collectors.joining("&"));
        return hmacSha256Hex(canonical);
    }

    public boolean verifySignature(Map<String, Object> data, String signature) {
        if (signature == null || signature.isBlank() || data == null || data.isEmpty()) {
            return false;
        }
        String expected = computeSignature(data);
        if (expected.isEmpty()) {
            return false;
        }
        byte[] expectedBytes = expected.getBytes(StandardCharsets.UTF_8);
        byte[] actualBytes = signature.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expectedBytes, actualBytes);
    }

    private String formatValue(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal.stripTrailingZeros().toPlainString();
        }
        return String.valueOf(value);
    }

    private String hmacSha256Hex(String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            SecretKeySpec keySpec = new SecretKeySpec(checksumKey.getBytes(StandardCharsets.UTF_8), HMAC_SHA256);
            mac.init(keySpec);
            byte[] raw = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(raw.length * 2);
            for (byte b : raw) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Không thể khởi tạo bộ xác thực chữ ký HMAC-SHA256", ex);
        }
    }
}
