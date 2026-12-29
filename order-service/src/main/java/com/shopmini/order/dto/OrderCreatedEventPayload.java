package com.shopmini.order.dto;

import java.math.BigDecimal;

public record OrderCreatedEventPayload(
        Long orderId,
        String orderCode,
        Long userId,
        BigDecimal finalAmount,
        String paymentMethod,
        String status
) {
}
