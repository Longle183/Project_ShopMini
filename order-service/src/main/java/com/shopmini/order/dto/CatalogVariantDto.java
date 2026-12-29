package com.shopmini.order.dto;

import java.math.BigDecimal;

public record CatalogVariantDto(
        Long variantId,
        Long productId,
        Long shopId,
        String productName,
        String sku,
        String variantName,
        BigDecimal price,
        String imageUrl,
        int availableStock,
        boolean active
) {
}
