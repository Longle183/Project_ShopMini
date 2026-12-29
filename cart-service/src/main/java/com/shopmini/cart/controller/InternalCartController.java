package com.shopmini.cart.controller;

import com.shopmini.cart.dto.CartDto;
import com.shopmini.cart.service.CartService;
import com.shopmini.common.dto.ApiResponse;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/cart")
public class InternalCartController {

    private final CartService cartService;

    public InternalCartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping("/{userId}")
    public ApiResponse<CartDto> getCart(@PathVariable Long userId) {
        return ApiResponse.ok(cartService.getCart(userId));
    }

    @DeleteMapping("/{userId}")
    public ApiResponse<Void> clearCart(@PathVariable Long userId) {
        cartService.clearCart(userId);
        return ApiResponse.ok(null, "Đã xóa giỏ hàng");
    }
}
