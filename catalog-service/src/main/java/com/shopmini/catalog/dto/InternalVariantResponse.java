package com.shopmini.catalog.dto;

import com.shopmini.catalog.entity.Product;
import com.shopmini.catalog.entity.ProductVariant;

import java.math.BigDecimal;

public record InternalVariantResponse(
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
    public static InternalVariantResponse from(ProductVariant variant) {
        Product product = variant.getProduct();
        String img = variant.getImageUrl() != null && !variant.getImageUrl().isBlank()
                ? variant.getImageUrl()
                : product.getThumbnailUrl();
        return new InternalVariantResponse(
                variant.getId(),
                product.getId(),
                product.getShopId(),
                product.getName(),
                variant.getSku(),
                variant.getVariantName(),
                variant.getPrice(),
                img,
                variant.getAvailableStock(),
                variant.isActive() && product.isActive()
        );
    }
}
