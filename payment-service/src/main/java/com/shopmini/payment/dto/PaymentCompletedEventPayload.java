package com.shopmini.payment.dto;

public record PaymentCompletedEventPayload(
        Long orderId,
        Long paymentId
) {
}
