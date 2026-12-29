package com.shopmini.order.dto;

import java.util.List;

public record InventoryOperationRequest(
        Long orderId,
        List<InventoryItemPayload> items
) {
}
