package com.shopmini.catalog.dto;

import com.shopmini.catalog.entity.Brand;

public record BrandResponse(
        Long id,
        String name,
        String slug,
        String description,
        String logoUrl,
        boolean active
) {
    public static BrandResponse from(Brand brand) {
        return new BrandResponse(
                brand.getId(),
                brand.getName(),
                brand.getSlug(),
                brand.getDescription(),
                brand.getLogoUrl(),
                brand.isActive()
        );
    }
}
