package com.shopmini.order.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CouponValidateRequest(
        @NotBlank(message = "Mã giảm giá không được để trống")
        String code,

        @NotNull(message = "Giá trị đơn hàng không được để trống")
        @DecimalMin(value = "0", message = "Giá trị đơn hàng không hợp lệ")
        BigDecimal orderAmount
) {
}
