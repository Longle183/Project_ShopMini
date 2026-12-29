package com.shopmini.cart.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AddToCartRequest(
        @NotNull(message = "Mã biến thể không được để trống")
        Long variantId,

        @Min(value = 1, message = "Số lượng phải lớn hơn hoặc bằng 1")
        int quantity
) {
}
