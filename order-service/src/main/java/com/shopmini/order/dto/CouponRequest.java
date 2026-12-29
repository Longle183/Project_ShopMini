package com.shopmini.order.dto;

import com.shopmini.order.entity.DiscountType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

public record CouponRequest(
        @NotBlank(message = "Mã giảm giá không được để trống")
        String code,

        String description,

        @NotNull(message = "Loại giảm giá không được để trống")
        DiscountType discountType,

        @NotNull(message = "Giá trị giảm không được để trống")
        @DecimalMin(value = "1", message = "Giá trị giảm phải lớn hơn 0")
        BigDecimal discountValue,

        @DecimalMin(value = "0", message = "Đơn tối thiểu không hợp lệ")
        BigDecimal minOrderAmount,

        @DecimalMin(value = "0", message = "Giảm tối đa không hợp lệ")
        BigDecimal maxDiscountAmount,

        @Min(value = 1, message = "Giới hạn lượt dùng phải lớn hơn 0")
        Integer usageLimit,

        Instant validFrom,

        Instant validTo,

        Boolean active
) {
}
