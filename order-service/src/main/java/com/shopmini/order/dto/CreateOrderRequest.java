package com.shopmini.order.dto;

import com.shopmini.order.entity.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CreateOrderRequest(
        @NotBlank(message = "Tên người nhận không được để trống")
        String shippingName,

        @NotBlank(message = "Số điện thoại người nhận không được để trống")
        String shippingPhone,

        @NotBlank(message = "Địa chỉ giao hàng không được để trống")
        String shippingAddress,

        String note,

        @NotNull(message = "Phương thức thanh toán không được để trống")
        PaymentMethod paymentMethod,

        String couponCode,

        @Valid
        List<CreateOrderItemRequest> items
) {
}
