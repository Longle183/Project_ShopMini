package com.shopmini.payment.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderStatusChangedEventPayload(
        Long orderId,
        String orderCode,
        Long userId,
        String oldStatus,
        String newStatus,
        String paymentMethod
) {
}
