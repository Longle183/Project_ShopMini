package com.shopmini.order.dto;

import java.math.BigDecimal;

public record PaymentCreateRequest(
        Long orderId,
        Long userId,
        BigDecimal amount,
        String paymentMethod
) {
}
