package com.shopmini.catalog.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record ProductRequest(
        Long shopId,

        @NotNull(message = "Danh mục không được để trống")
        Long categoryId,

        @NotNull(message = "Thương hiệu không được để trống")
        Long brandId,

        @NotBlank(message = "Tên sản phẩm không được để trống")
        @Size(max = 255)
        String name,

        @Size(max = 255)
        String slug,

        String description,

        @NotNull(message = "Giá cơ bản không được để trống")
        @DecimalMin(value = "0", message = "Giá không được âm")
        BigDecimal basePrice,

        @Size(max = 500)
        String thumbnailUrl,

        List<String> imageUrls,

        Boolean active,

        List<ProductSpecItem> specifications,

        List<String> commitments,

        List<String> highlights,

        List<String> promotions,

        @Valid
        List<ProductVariantRequest> variants
) {
}
