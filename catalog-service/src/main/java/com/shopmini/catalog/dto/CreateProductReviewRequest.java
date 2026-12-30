package com.shopmini.catalog.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateProductReviewRequest(
        @Min(value = 1, message = "Số sao tối thiểu là 1")
        @Max(value = 5, message = "Số sao tối đa là 5")
        int rating,

        @Min(1) @Max(5)
        Integer performanceRating,

        @Min(1) @Max(5)
        Integer batteryRating,

        @Min(1) @Max(5)
        Integer qualityRating,

        @NotBlank(message = "Nội dung đánh giá không được để trống")
        @Size(min = 10, max = 2000, message = "Nội dung đánh giá phải từ 10 đến 2000 ký tự")
        String comment,

        @Size(max = 120)
        String reviewerName
) {
}
