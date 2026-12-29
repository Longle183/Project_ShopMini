package com.shopmini.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "Tên danh mục không được để trống")
        @Size(max = 120)
        String name,

        @Size(max = 140)
        String slug,

        @Size(max = 500)
        String description,

        @Size(max = 500)
        String imageUrl,

        Boolean active
) {
}
