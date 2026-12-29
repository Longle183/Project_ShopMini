package com.shopmini.catalog.dto;

import java.util.List;

public record OrderCancelledEventPayload(
        Long orderId,
        String inventoryMode,
        List<InventoryItemRequest> items
) {
}
