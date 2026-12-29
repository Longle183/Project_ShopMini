package com.shopmini.order.dto;

import java.math.BigDecimal;

public record CartItemDto(
        Long variantId,
        Long productId,
        Long shopId,
        String productName,
        String sku,
        String variantName,
        String imageUrl,
        BigDecimal unitPrice,
        int quantity,
        BigDecimal lineTotal
) {
}
