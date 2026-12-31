package com.shopmini.catalog.dto;

import com.shopmini.catalog.entity.Product;

import java.math.BigDecimal;

public record ProductSummaryResponse(
        Long id,
        Long shopId,
        Long categoryId,
        String categoryName,
        Long brandId,
        String brandName,
        String name,
        String slug,
        BigDecimal basePrice,
        String thumbnailUrl,
        boolean active,
        double averageRating,
        long reviewCount
) {
    public static ProductSummaryResponse from(Product product) {
        return from(product, 0.0, 0L);
    }

    public static ProductSummaryResponse from(Product product, double averageRating, long reviewCount) {
        return new ProductSummaryResponse(
                product.getId(),
                product.getShopId(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getBrand().getId(),
                product.getBrand().getName(),
                product.getName(),
                product.getSlug(),
                product.getBasePrice(),
                product.getThumbnailUrl(),
                product.isActive(),
                averageRating,
                reviewCount
        );
    }
}
