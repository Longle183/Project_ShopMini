package com.shopmini.payment.dto;

public record PaymentFailedEventPayload(
        Long orderId,
        Long paymentId,
        String reason
) {
}
