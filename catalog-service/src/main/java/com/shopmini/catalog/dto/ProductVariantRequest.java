package com.shopmini.catalog.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductVariantRequest(
        Long id,

        @NotBlank(message = "SKU không được để trống")
        @Size(max = 100)
        String sku,

        @NotBlank(message = "Tên biến thể không được để trống")
        @Size(max = 200)
        String variantName,

        String attributesJson,

        @NotNull(message = "Giá biến thể không được để trống")
        @DecimalMin(value = "0", message = "Giá không được âm")
        BigDecimal price,

        @Size(max = 500)
        String imageUrl,

        @NotNull(message = "Số lượng tồn kho không được để trống")
        @Min(value = 0, message = "Số lượng tồn kho không được âm")
        Integer stockQuantity,

        Boolean active
) {
}
