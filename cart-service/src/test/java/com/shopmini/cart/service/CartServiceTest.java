package com.shopmini.cart.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopmini.cart.client.CatalogClient;
import com.shopmini.cart.dto.AddToCartRequest;
import com.shopmini.cart.dto.CartDto;
import com.shopmini.cart.dto.CartItemDto;
import com.shopmini.cart.dto.CatalogVariantDto;
import com.shopmini.cart.dto.UpdateCartItemRequest;
import com.shopmini.common.exception.AppException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private CatalogClient catalogClient;

    private ObjectMapper objectMapper;
    private CartService cartService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        cartService = new CartService(redisTemplate, catalogClient, objectMapper);
    }

    @Test
    void addItem_callsCatalogClientAndStoresSnapshotWithTtl() throws Exception {
        Long userId = 10L;
        CatalogVariantDto variant = new CatalogVariantDto(
                101L, 50L, 7L, "Áo thun cotton", "AT-DEN-L", "Đen - L",
                new BigDecimal("199000"), "https://img.example.com/at.jpg", 20, true
        );
        when(catalogClient.getVariant(101L)).thenReturn(variant);
        when(valueOperations.get("cart:10")).thenReturn(null);

        CartDto result = cartService.addItem(userId, new AddToCartRequest(101L, 2));

        assertThat(result.userId()).isEqualTo(10L);
        assertThat(result.items()).hasSize(1);
        CartItemDto item = result.items().get(0);
        assertThat(item.variantId()).isEqualTo(101L);
        assertThat(item.productId()).isEqualTo(50L);
        assertThat(item.shopId()).isEqualTo(7L);
        assertThat(item.productName()).isEqualTo("Áo thun cotton");
        assertThat(item.sku()).isEqualTo("AT-DEN-L");
        assertThat(item.variantName()).isEqualTo("Đen - L");
        assertThat(item.imageUrl()).isEqualTo("https://img.example.com/at.jpg");
        assertThat(item.unitPrice()).isEqualByComparingTo("199000");
        assertThat(item.quantity()).isEqualTo(2);
        assertThat(item.lineTotal()).isEqualByComparingTo("398000");
        assertThat(result.totalItems()).isEqualTo(2);
        assertThat(result.totalAmount()).isEqualByComparingTo("398000");

        ArgumentCaptor<String> jsonCaptor = ArgumentCaptor.forClass(String.class);
        verify(valueOperations).set(eq("cart:10"), jsonCaptor.capture(), eq(Duration.ofDays(30)));
        CartDto stored = objectMapper.readValue(jsonCaptor.getValue(), CartDto.class);
        assertThat(stored.totalAmount()).isEqualByComparingTo("398000");
    }

    @Test
    void addItem_duplicateVariantMergesQuantityAndRefreshesSnapshot() throws Exception {
        Long userId = 11L;
        CartItemDto existingItem = new CartItemDto(
                101L, 50L, 7L, "Áo thun cũ", "AT-DEN-L", "Đen - L",
                "https://img.example.com/old.jpg", new BigDecimal("180000"), 2, new BigDecimal("360000")
        );
        CartDto existingCart = CartDto.of(userId, List.of(existingItem));
        when(valueOperations.get("cart:11")).thenReturn(objectMapper.writeValueAsString(existingCart));

        CatalogVariantDto latestVariant = new CatalogVariantDto(
                101L, 50L, 7L, "Áo thun mới", "AT-DEN-L", "Đen - L",
                new BigDecimal("200000"), "https://img.example.com/new.jpg", 10, true
        );
        when(catalogClient.getVariant(101L)).thenReturn(latestVariant);

        CartDto result = cartService.addItem(userId, new AddToCartRequest(101L, 3));

        assertThat(result.items()).hasSize(1);
        CartItemDto merged = result.items().get(0);
        assertThat(merged.quantity()).isEqualTo(5);
        assertThat(merged.productName()).isEqualTo("Áo thun mới");
        assertThat(merged.imageUrl()).isEqualTo("https://img.example.com/new.jpg");
        assertThat(merged.unitPrice()).isEqualByComparingTo("200000");
        assertThat(merged.lineTotal()).isEqualByComparingTo("1000000");
        assertThat(result.totalItems()).isEqualTo(5);
        assertThat(result.totalAmount()).isEqualByComparingTo("1000000");
    }

    @Test
    void addItem_exceedingAvailableStockThrowsConflict() throws Exception {
        Long userId = 12L;
        CartItemDto existingItem = new CartItemDto(
                101L, 50L, 7L, "Áo thun", "AT-DEN-L", "Đen - L",
                null, new BigDecimal("199000"), 4, new BigDecimal("796000")
        );
        CartDto existingCart = CartDto.of(userId, List.of(existingItem));
        when(valueOperations.get("cart:12")).thenReturn(objectMapper.writeValueAsString(existingCart));

        CatalogVariantDto variant = new CatalogVariantDto(
                101L, 50L, 7L, "Áo thun", "AT-DEN-L", "Đen - L",
                new BigDecimal("199000"), null, 5, true
        );
        when(catalogClient.getVariant(101L)).thenReturn(variant);

        assertThatThrownBy(() -> cartService.addItem(userId, new AddToCartRequest(101L, 2)))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getStatus())
                .isEqualTo(HttpStatus.CONFLICT);

        verify(valueOperations, never()).set(any(), any(), any(Duration.class));
    }

    @Test
    void addItem_inactiveVariantThrowsBadRequest() {
        Long userId = 13L;
        CatalogVariantDto inactiveVariant = new CatalogVariantDto(
                102L, 51L, 7L, "Quần jean", "QJ-XANH-M", "Xanh - M",
                new BigDecimal("350000"), null, 10, false
        );
        when(catalogClient.getVariant(102L)).thenReturn(inactiveVariant);

        assertThatThrownBy(() -> cartService.addItem(userId, new AddToCartRequest(102L, 1)))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getStatus())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        verify(valueOperations, never()).set(any(), any(), any(Duration.class));
    }

    @Test
    void addItem_multipleVariantsCalculatesTotalItemsAndTotalAmountAccurately() throws Exception {
        Long userId = 14L;
        CartItemDto firstItem = new CartItemDto(
                101L, 50L, 7L, "Áo thun", "AT-DEN-L", "Đen - L",
                null, new BigDecimal("150000"), 2, new BigDecimal("300000")
        );
        CartDto existingCart = CartDto.of(userId, List.of(firstItem));
        when(valueOperations.get("cart:14")).thenReturn(objectMapper.writeValueAsString(existingCart));

        CatalogVariantDto secondVariant = new CatalogVariantDto(
                202L, 60L, 8L, "Giày sneaker", "GS-TRANG-42", "Trắng - 42",
                new BigDecimal("850000"), "https://img.example.com/shoe.jpg", 15, true
        );
        when(catalogClient.getVariant(202L)).thenReturn(secondVariant);

        CartDto result = cartService.addItem(userId, new AddToCartRequest(202L, 1));

        assertThat(result.items()).hasSize(2);
        assertThat(result.totalItems()).isEqualTo(3);
        assertThat(result.totalAmount()).isEqualByComparingTo("1150000");
    }

    @Test
    void updateItem_nonPositiveQuantityRemovesItemAndDeletesKeyWhenEmpty() throws Exception {
        Long userId = 15L;
        CartItemDto onlyItem = new CartItemDto(
                101L, 50L, 7L, "Áo thun", "AT-DEN-L", "Đen - L",
                null, new BigDecimal("150000"), 2, new BigDecimal("300000")
        );
        CartDto existingCart = CartDto.of(userId, List.of(onlyItem));
        when(valueOperations.get("cart:15")).thenReturn(objectMapper.writeValueAsString(existingCart));

        CartDto result = cartService.updateItem(userId, 101L, new UpdateCartItemRequest(0));

        assertThat(result.items()).isEmpty();
        assertThat(result.totalItems()).isZero();
        assertThat(result.totalAmount()).isEqualByComparingTo("0");
        verify(redisTemplate).delete("cart:15");
    }

    @Test
    void updateItem_positiveQuantityChecksStockAndUpdatesCart() throws Exception {
        Long userId = 16L;
        CartItemDto existingItem = new CartItemDto(
                101L, 50L, 7L, "Áo thun", "AT-DEN-L", "Đen - L",
                null, new BigDecimal("150000"), 2, new BigDecimal("300000")
        );
        CartDto existingCart = CartDto.of(userId, List.of(existingItem));
        when(valueOperations.get("cart:16")).thenReturn(objectMapper.writeValueAsString(existingCart));

        CatalogVariantDto variant = new CatalogVariantDto(
                101L, 50L, 7L, "Áo thun", "AT-DEN-L", "Đen - L",
                new BigDecimal("160000"), null, 10, true
        );
        when(catalogClient.getVariant(101L)).thenReturn(variant);

        CartDto result = cartService.updateItem(userId, 101L, new UpdateCartItemRequest(4));

        assertThat(result.totalItems()).isEqualTo(4);
        assertThat(result.totalAmount()).isEqualByComparingTo("640000");
        verify(valueOperations).set(eq("cart:16"), any(String.class), eq(Duration.ofDays(30)));
    }

    @Test
    void clearCart_deletesRedisKey() {
        cartService.clearCart(17L);
        verify(redisTemplate).delete("cart:17");
    }
}
