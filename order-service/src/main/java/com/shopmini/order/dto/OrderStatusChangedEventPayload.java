package com.shopmini.order.dto;

public record OrderStatusChangedEventPayload(
        Long orderId,
        String orderCode,
        Long userId,
        String oldStatus,
        String newStatus,
        String paymentMethod
) {
}
