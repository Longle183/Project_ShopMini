package com.shopmini.order.dto;

import com.shopmini.order.entity.OrderItem;

import java.math.BigDecimal;

public record OrderItemResponse(
        Long id,
        Long shopId,
        Long productId,
        Long variantId,
        String productName,
        String sku,
        String variantName,
        String imageUrl,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal lineTotal
) {
    public static OrderItemResponse from(OrderItem item) {
        return new OrderItemResponse(
                item.getId(),
                item.getShopId(),
                item.getProductId(),
                item.getVariantId(),
                item.getProductName(),
                item.getSku(),
                item.getVariantName(),
                item.getImageUrl(),
                item.getUnitPrice(),
                item.getQuantity(),
                item.getLineTotal()
        );
    }
}
