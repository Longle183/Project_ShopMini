package com.shopmini.order.controller;

import com.shopmini.common.dto.ApiResponse;
import com.shopmini.order.dto.CouponValidateRequest;
import com.shopmini.order.dto.CouponValidateResponse;
import com.shopmini.order.service.CouponService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/coupons")
public class CouponController {

    private final CouponService couponService;

    public CouponController(CouponService couponService) {
        this.couponService = couponService;
    }

    @PostMapping("/validate")
    public ApiResponse<CouponValidateResponse> validateCoupon(@Valid @RequestBody CouponValidateRequest request) {
        CouponValidateResponse result = couponService.validateCoupon(request.code(), request.orderAmount());
        return ApiResponse.ok(result, result.message());
    }
}
