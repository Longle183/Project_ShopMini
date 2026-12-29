package com.shopmini.catalog.dto;

import com.shopmini.catalog.entity.ProductVariant;

import java.math.BigDecimal;

public record ProductVariantResponse(
        Long id,
        String sku,
        String variantName,
        String attributesJson,
        BigDecimal price,
        String imageUrl,
        int stockQuantity,
        int reservedQuantity,
        int availableStock,
        boolean active
) {
    public static ProductVariantResponse from(ProductVariant variant) {
        return new ProductVariantResponse(
                variant.getId(),
                variant.getSku(),
                variant.getVariantName(),
                variant.getAttributesJson(),
                variant.getPrice(),
                variant.getImageUrl(),
                variant.getStockQuantity(),
                variant.getReservedQuantity(),
                variant.getAvailableStock(),
                variant.isActive()
        );
    }
}
