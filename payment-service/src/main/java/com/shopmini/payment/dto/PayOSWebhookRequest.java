package com.shopmini.payment.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PayOSWebhookRequest(
        Long orderCode,
        Long orderId,
        BigDecimal amount,
        String status,
        String code,
        String desc,
        String reference,
        String signature
) {

    public Long resolvedOrderId() {
        return orderId != null ? orderId : orderCode;
    }

    public Map<String, Object> toSignableMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        if (orderCode != null) {
            map.put("orderCode", orderCode);
        }
        if (orderId != null) {
            map.put("orderId", orderId);
        }
        if (amount != null) {
            map.put("amount", amount);
        }
        if (status != null) {
            map.put("status", status);
        }
        if (code != null) {
            map.put("code", code);
        }
        if (reference != null) {
            map.put("reference", reference);
        }
        return map;
    }
}
