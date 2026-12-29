package com.shopmini.order.dto;

import java.math.BigDecimal;

public record CouponValidateResponse(
        String code,
        boolean valid,
        BigDecimal discountAmount,
        BigDecimal finalAmount,
        String message
) {
}
