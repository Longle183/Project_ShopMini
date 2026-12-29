package com.shopmini.order.controller;

import com.shopmini.common.dto.ApiResponse;
import com.shopmini.common.security.UserContextHeaders;
import com.shopmini.order.dto.CouponRequest;
import com.shopmini.order.dto.CouponResponse;
import com.shopmini.order.dto.PagedResponse;
import com.shopmini.order.service.CouponService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/coupons")
public class AdminCouponController {

    private final CouponService couponService;

    public AdminCouponController(CouponService couponService) {
        this.couponService = couponService;
    }

    @GetMapping
    public ApiResponse<PagedResponse<CouponResponse>> getAllCoupons(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String rolesHeader,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        RequestHeaderUtils.requireAdmin(rolesHeader);
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(couponService.getAllCoupons(
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        ));
    }

    @GetMapping("/{id}")
    public ApiResponse<CouponResponse> getCouponById(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String rolesHeader,
            @PathVariable Long id
    ) {
        RequestHeaderUtils.requireAdmin(rolesHeader);
        return ApiResponse.ok(couponService.getCouponById(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CouponResponse> createCoupon(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String rolesHeader,
            @Valid @RequestBody CouponRequest request
    ) {
        RequestHeaderUtils.requireAdmin(rolesHeader);
        return ApiResponse.ok(couponService.createCoupon(request), "Tạo mã giảm giá thành công");
    }

    @PutMapping("/{id}")
    public ApiResponse<CouponResponse> updateCoupon(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String rolesHeader,
            @PathVariable Long id,
            @Valid @RequestBody CouponRequest request
    ) {
        RequestHeaderUtils.requireAdmin(rolesHeader);
        return ApiResponse.ok(couponService.updateCoupon(id, request), "Cập nhật mã giảm giá thành công");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteCoupon(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String rolesHeader,
            @PathVariable Long id
    ) {
        RequestHeaderUtils.requireAdmin(rolesHeader);
        couponService.deleteCoupon(id);
        return ApiResponse.ok(null, "Đã xóa mã giảm giá");
    }
}
