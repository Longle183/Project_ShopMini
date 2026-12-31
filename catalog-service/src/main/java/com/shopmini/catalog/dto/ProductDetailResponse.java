package com.shopmini.catalog.dto;

import com.shopmini.catalog.entity.Product;

import java.math.BigDecimal;
import java.util.List;

public record ProductDetailResponse(
        Long id,
        Long shopId,
        Long categoryId,
        String categoryName,
        Long brandId,
        String brandName,
        String name,
        String slug,
        String description,
        BigDecimal basePrice,
        String thumbnailUrl,
        List<String> imageUrls,
        boolean active,
        List<ProductSpecItem> specifications,
        List<String> commitments,
        List<String> highlights,
        List<String> promotions,
        List<ProductVariantResponse> variants
) {
    public static ProductDetailResponse from(Product product) {
        List<ProductVariantResponse> variantResponses = product.getVariants().stream()
                .map(ProductVariantResponse::from)
                .toList();
        return new ProductDetailResponse(
                product.getId(),
                product.getShopId(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getBrand().getId(),
                product.getBrand().getName(),
                product.getName(),
                product.getSlug(),
                product.getDescription(),
                product.getBasePrice(),
                product.getThumbnailUrl(),
                ProductDetailsJson.readStrings(product.getImageUrlsJson()),
                product.isActive(),
                ProductDetailsJson.readSpecs(product.getSpecificationsJson()),
                ProductDetailsJson.readStrings(product.getCommitmentsJson()),
                ProductDetailsJson.readStrings(product.getHighlightsJson()),
                ProductDetailsJson.readStrings(product.getPromotionsJson()),
                variantResponses
        );
    }
}
