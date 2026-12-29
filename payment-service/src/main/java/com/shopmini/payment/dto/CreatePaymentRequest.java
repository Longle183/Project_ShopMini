package com.shopmini.payment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreatePaymentRequest(
        @NotNull(message = "orderId không được để trống")
        Long orderId,

        @NotNull(message = "userId không được để trống")
        Long userId,

        @NotNull(message = "Số tiền thanh toán không được để trống")
        @DecimalMin(value = "0", message = "Số tiền thanh toán không hợp lệ")
        BigDecimal amount,

        @NotBlank(message = "Phương thức thanh toán không được để trống")
        String paymentMethod
) {
}
