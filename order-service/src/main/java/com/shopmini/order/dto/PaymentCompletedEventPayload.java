package com.shopmini.order.dto;

public record PaymentCompletedEventPayload(
        Long orderId,
        Long paymentId
) {
}
