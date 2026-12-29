package com.shopmini.cart.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartDto(
        Long userId,
        List<CartItemDto> items,
        int totalItems,
        BigDecimal totalAmount
) {
    public static CartDto empty(Long userId) {
        return new CartDto(userId, List.of(), 0, BigDecimal.ZERO);
    }

    public static CartDto of(Long userId, List<CartItemDto> items) {
        List<CartItemDto> safeItems = items == null ? List.of() : List.copyOf(items);
        int totalItems = safeItems.stream()
                .mapToInt(CartItemDto::quantity)
                .sum();
        BigDecimal totalAmount = safeItems.stream()
                .map(CartItemDto::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartDto(userId, safeItems, totalItems, totalAmount);
    }
}
