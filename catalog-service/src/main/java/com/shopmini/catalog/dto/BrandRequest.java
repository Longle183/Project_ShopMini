package com.shopmini.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BrandRequest(
        @NotBlank(message = "Tên thương hiệu không được để trống")
        @Size(max = 120)
        String name,

        @Size(max = 140)
        String slug,

        @Size(max = 500)
        String description,

        @Size(max = 500)
        String logoUrl,

        Boolean active
) {
}
