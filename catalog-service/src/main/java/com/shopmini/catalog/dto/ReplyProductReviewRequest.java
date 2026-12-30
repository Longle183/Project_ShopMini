package com.shopmini.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReplyProductReviewRequest(
        @NotBlank(message = "Nội dung phản hồi không được để trống")
        @Size(max = 2000)
        String reply
) {
}
