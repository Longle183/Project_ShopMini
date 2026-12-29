package com.shopmini.cart.controller;

import com.shopmini.cart.dto.AddToCartRequest;
import com.shopmini.cart.dto.CartDto;
import com.shopmini.cart.dto.UpdateCartItemRequest;
import com.shopmini.cart.service.CartService;
import com.shopmini.common.dto.ApiResponse;
import com.shopmini.common.exception.AppException;
import com.shopmini.common.security.UserContextHeaders;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ApiResponse<CartDto> getCart(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader) {
        Long userId = requireUserId(userIdHeader);
        return ApiResponse.ok(cartService.getCart(userId));
    }

    @PostMapping("/items")
    public ApiResponse<CartDto> addItem(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader,
            @Valid @RequestBody AddToCartRequest request) {
        Long userId = requireUserId(userIdHeader);
        return ApiResponse.ok(cartService.addItem(userId, request), "Đã thêm sản phẩm vào giỏ hàng");
    }

    @PutMapping("/items/{variantId}")
    public ApiResponse<CartDto> updateItem(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader,
            @PathVariable Long variantId,
            @Valid @RequestBody UpdateCartItemRequest request) {
        Long userId = requireUserId(userIdHeader);
        return ApiResponse.ok(cartService.updateItem(userId, variantId, request), "Đã cập nhật giỏ hàng");
    }

    @DeleteMapping("/items/{variantId}")
    public ApiResponse<CartDto> removeItem(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader,
            @PathVariable Long variantId) {
        Long userId = requireUserId(userIdHeader);
        return ApiResponse.ok(cartService.removeItem(userId, variantId), "Đã xóa sản phẩm khỏi giỏ hàng");
    }

    @DeleteMapping
    public ApiResponse<Void> clearCart(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader) {
        Long userId = requireUserId(userIdHeader);
        cartService.clearCart(userId);
        return ApiResponse.ok(null, "Đã xóa toàn bộ giỏ hàng");
    }

    private Long requireUserId(String userIdHeader) {
        if (userIdHeader == null || userIdHeader.isBlank()) {
            throw AppException.unauthorized("Thiếu thông tin xác thực người dùng");
        }
        try {
            return Long.parseLong(userIdHeader.trim());
        } catch (NumberFormatException ex) {
            throw AppException.unauthorized("Thông tin người dùng không hợp lệ");
        }
    }
}
