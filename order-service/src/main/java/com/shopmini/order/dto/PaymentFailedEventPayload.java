package com.shopmini.order.dto;

public record PaymentFailedEventPayload(
        Long orderId,
        Long paymentId,
        String reason
) {
}
