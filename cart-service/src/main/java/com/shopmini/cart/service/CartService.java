package com.shopmini.cart.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopmini.cart.client.CatalogClient;
import com.shopmini.cart.dto.AddToCartRequest;
import com.shopmini.cart.dto.CartDto;
import com.shopmini.cart.dto.CartItemDto;
import com.shopmini.cart.dto.CatalogVariantDto;
import com.shopmini.cart.dto.UpdateCartItemRequest;
import com.shopmini.common.exception.AppException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
public class CartService {

    private static final Logger log = LoggerFactory.getLogger(CartService.class);
    private static final String CART_KEY_PREFIX = "cart:";
    private static final long DEFAULT_TTL_DAYS = 30L;

    private final RedisTemplate<String, String> redisTemplate;
    private final CatalogClient catalogClient;
    private final ObjectMapper objectMapper;
    private final Duration cartTtl;

    public CartService(RedisTemplate<String, String> redisTemplate,
                       CatalogClient catalogClient,
                       ObjectMapper objectMapper) {
        this(redisTemplate, catalogClient, objectMapper, DEFAULT_TTL_DAYS);
    }

    @Autowired
    public CartService(RedisTemplate<String, String> redisTemplate,
                       CatalogClient catalogClient,
                       ObjectMapper objectMapper,
                       @Value("${app.cart.ttl-days:30}") long ttlDays) {
        this.redisTemplate = redisTemplate;
        this.catalogClient = catalogClient;
        this.objectMapper = objectMapper;
        this.cartTtl = Duration.ofDays(ttlDays);
    }

    public CartDto getCart(Long userId) {
        String raw = redisTemplate.opsForValue().get(cartKey(userId));
        if (raw == null || raw.isBlank()) {
            return CartDto.empty(userId);
        }
        try {
            CartDto cart = objectMapper.readValue(raw, CartDto.class);
            return CartDto.of(userId, cart.items());
        } catch (JsonProcessingException ex) {
            log.warn("Corrupt cart payload in Redis for user {}, returning empty cart", userId, ex);
            return CartDto.empty(userId);
        }
    }

    public CartDto addItem(Long userId, AddToCartRequest request) {
        if (request.quantity() < 1) {
            throw AppException.badRequest("Số lượng phải lớn hơn hoặc bằng 1");
        }

        CatalogVariantDto variant = catalogClient.getVariant(request.variantId());
        if (!variant.active()) {
            throw AppException.badRequest("Sản phẩm hoặc biến thể hiện không khả dụng");
        }

        CartDto currentCart = getCart(userId);
        List<CartItemDto> items = new ArrayList<>(currentCart.items());

        int existingIndex = -1;
        int existingQty = 0;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).variantId().equals(request.variantId())) {
                existingIndex = i;
                existingQty = items.get(i).quantity();
                break;
            }
        }

        int newQuantity = existingQty + request.quantity();
        if (newQuantity > variant.availableStock()) {
            throw AppException.conflict("Số lượng vượt quá tồn kho khả dụng (còn " + variant.availableStock() + " sản phẩm)");
        }

        CartItemDto updatedItem = toCartItem(variant, newQuantity);
        if (existingIndex >= 0) {
            items.set(existingIndex, updatedItem);
        } else {
            items.add(updatedItem);
        }

        return saveCart(userId, items);
    }

    public CartDto updateItem(Long userId, Long variantId, UpdateCartItemRequest request) {
        if (request.quantity() == null || request.quantity() <= 0) {
            return removeItem(userId, variantId);
        }

        CartDto currentCart = getCart(userId);
        List<CartItemDto> items = new ArrayList<>(currentCart.items());

        int existingIndex = -1;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).variantId().equals(variantId)) {
                existingIndex = i;
                break;
            }
        }
        if (existingIndex < 0) {
            throw AppException.notFound("Sản phẩm không có trong giỏ hàng");
        }

        CatalogVariantDto variant = catalogClient.getVariant(variantId);
        if (!variant.active()) {
            throw AppException.badRequest("Sản phẩm hoặc biến thể hiện không khả dụng");
        }
        if (request.quantity() > variant.availableStock()) {
            throw AppException.conflict("Số lượng vượt quá tồn kho khả dụng (còn " + variant.availableStock() + " sản phẩm)");
        }

        items.set(existingIndex, toCartItem(variant, request.quantity()));
        return saveCart(userId, items);
    }

    public CartDto removeItem(Long userId, Long variantId) {
        CartDto currentCart = getCart(userId);
        List<CartItemDto> remaining = currentCart.items().stream()
                .filter(item -> !item.variantId().equals(variantId))
                .toList();

        if (remaining.isEmpty()) {
            redisTemplate.delete(cartKey(userId));
            return CartDto.empty(userId);
        }
        return saveCart(userId, remaining);
    }

    public void clearCart(Long userId) {
        redisTemplate.delete(cartKey(userId));
    }

    private CartDto saveCart(Long userId, List<CartItemDto> items) {
        CartDto updated = CartDto.of(userId, items);
        try {
            String json = objectMapper.writeValueAsString(updated);
            redisTemplate.opsForValue().set(cartKey(userId), json, cartTtl);
            return updated;
        } catch (JsonProcessingException ex) {
            log.error("Failed to serialize cart for user {}", userId, ex);
            throw new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "Không thể lưu giỏ hàng");
        }
    }

    private CartItemDto toCartItem(CatalogVariantDto variant, int quantity) {
        BigDecimal unitPrice = variant.price() == null
                ? BigDecimal.ZERO
                : variant.price().setScale(0, RoundingMode.HALF_UP);
        BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
        return new CartItemDto(
                variant.variantId(),
                variant.productId(),
                variant.shopId(),
                variant.productName(),
                variant.sku(),
                variant.variantName(),
                variant.imageUrl(),
                unitPrice,
                quantity,
                lineTotal
        );
    }

    private String cartKey(Long userId) {
        return CART_KEY_PREFIX + userId;
    }
}
