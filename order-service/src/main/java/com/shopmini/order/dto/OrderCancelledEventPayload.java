package com.shopmini.order.dto;

import java.util.List;

public record OrderCancelledEventPayload(
        Long orderId,
        Long userId,
        String orderCode,
        String inventoryMode,
        String paymentMethod,
        List<InventoryItemPayload> items
) {
}
