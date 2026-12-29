package com.shopmini.payment.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderCancelledEventPayload(
        Long orderId,
        Long userId,
        String orderCode,
        String inventoryMode,
        String paymentMethod
) {
}
