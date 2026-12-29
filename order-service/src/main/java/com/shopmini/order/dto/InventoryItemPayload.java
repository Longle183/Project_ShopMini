package com.shopmini.order.dto;

public record InventoryItemPayload(
        Long variantId,
        Integer quantity
) {
}
