package com.shopmini.order.dto;

import java.math.BigDecimal;

public record PaymentCreateResponse(
        Long id,
        Long orderId,
        BigDecimal amount,
        String paymentMethod,
        String status,
        String paymentUrl
) {
}
