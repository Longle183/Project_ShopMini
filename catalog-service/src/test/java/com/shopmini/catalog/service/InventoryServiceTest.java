package com.shopmini.catalog.service;

import com.shopmini.catalog.dto.InventoryItemRequest;
import com.shopmini.catalog.dto.InventoryOperationRequest;
import com.shopmini.catalog.dto.OrderCancelledEventPayload;
import com.shopmini.catalog.entity.InventoryReservation;
import com.shopmini.catalog.entity.Product;
import com.shopmini.catalog.entity.ProductVariant;
import com.shopmini.catalog.entity.ReservationStatus;
import com.shopmini.catalog.repository.InventoryReservationRepository;
import com.shopmini.catalog.repository.ProductVariantRepository;
import com.shopmini.common.exception.AppException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private ProductVariantRepository variantRepository;

    @Mock
    private InventoryReservationRepository reservationRepository;

    private InventoryService inventoryService;

    @BeforeEach
    void setUp() {
        inventoryService = new InventoryService(variantRepository, reservationRepository);
    }

    private ProductVariant buildVariant(Long id, String sku, int stock, int reserved) {
        Product product = new Product();
        product.setId(id * 10);
        product.setShopId(1L);
        product.setName("Sản phẩm " + id);
        product.setActive(true);

        ProductVariant variant = new ProductVariant();
        variant.setId(id);
        variant.setProduct(product);
        variant.setSku(sku);
        variant.setVariantName("Phiên bản " + id);
        variant.setPrice(BigDecimal.valueOf(10_000_000L));
        variant.setStockQuantity(stock);
        variant.setReservedQuantity(reserved);
        variant.setActive(true);
        return variant;
    }

    @Test
    void reserve_sufficientStock_increasesReservedAndSavesReservation() {
        ProductVariant v1 = buildVariant(1L, "SKU-1", 20, 5);
        ProductVariant v2 = buildVariant(2L, "SKU-2", 10, 0);

        when(reservationRepository.findByOrderIdForUpdate(100L)).thenReturn(List.of());
        when(variantRepository.findAllByIdInForUpdate(List.of(1L, 2L))).thenReturn(List.of(v1, v2));

        // Request items in unsorted order to verify deterministic sorted locking
        InventoryOperationRequest request = new InventoryOperationRequest(
                100L,
                List.of(
                        new InventoryItemRequest(2L, 3),
                        new InventoryItemRequest(1L, 5)
                )
        );

        inventoryService.reserve(request);

        assertThat(v1.getStockQuantity()).isEqualTo(20);
        assertThat(v1.getReservedQuantity()).isEqualTo(10);
        assertThat(v2.getStockQuantity()).isEqualTo(10);
        assertThat(v2.getReservedQuantity()).isEqualTo(3);

        verify(variantRepository).findAllByIdInForUpdate(List.of(1L, 2L));
        verify(variantRepository).saveAll(anyCollection());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<InventoryReservation>> captor = ArgumentCaptor.forClass(List.class);
        verify(reservationRepository).saveAll(captor.capture());
        List<InventoryReservation> saved = captor.getValue();
        assertThat(saved).hasSize(2);
        assertThat(saved).allSatisfy(res -> {
            assertThat(res.getOrderId()).isEqualTo(100L);
            assertThat(res.getStatus()).isEqualTo(ReservationStatus.RESERVED);
        });
    }

    @Test
    void reserve_insufficientAvailableStock_throwsConflictAndLeavesStockUnchanged() {
        ProductVariant v1 = buildVariant(1L, "SKU-1", 20, 5); // available = 15
        ProductVariant v2 = buildVariant(2L, "SKU-2", 10, 8); // available = 2

        when(reservationRepository.findByOrderIdForUpdate(101L)).thenReturn(List.of());
        when(variantRepository.findAllByIdInForUpdate(List.of(1L, 2L))).thenReturn(List.of(v1, v2));

        InventoryOperationRequest request = new InventoryOperationRequest(
                101L,
                List.of(
                        new InventoryItemRequest(1L, 5), // OK
                        new InventoryItemRequest(2L, 3)  // Exceeds available (2)
                )
        );

        assertThatThrownBy(() -> inventoryService.reserve(request))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));

        // Neither variant should be mutated
        assertThat(v1.getStockQuantity()).isEqualTo(20);
        assertThat(v1.getReservedQuantity()).isEqualTo(5);
        assertThat(v2.getStockQuantity()).isEqualTo(10);
        assertThat(v2.getReservedQuantity()).isEqualTo(8);

        verify(variantRepository, never()).saveAll(any());
        verify(reservationRepository, never()).saveAll(any());
    }

    @Test
    void confirm_onlineFlowWithReservedOrder_deductsStockAndReservedQuantity() {
        ProductVariant v1 = buildVariant(1L, "SKU-1", 20, 6);

        InventoryReservation existing = new InventoryReservation();
        existing.setId(10L);
        existing.setOrderId(200L);
        existing.setVariantId(1L);
        existing.setQuantity(4);
        existing.setStatus(ReservationStatus.RESERVED);

        when(reservationRepository.findByOrderIdForUpdate(200L)).thenReturn(List.of(existing));
        when(variantRepository.findAllByIdInForUpdate(List.of(1L))).thenReturn(List.of(v1));

        InventoryOperationRequest request = new InventoryOperationRequest(
                200L,
                List.of(new InventoryItemRequest(1L, 4))
        );

        inventoryService.confirm(request);

        assertThat(v1.getStockQuantity()).isEqualTo(16);
        assertThat(v1.getReservedQuantity()).isEqualTo(2);
        assertThat(existing.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);

        verify(variantRepository).saveAll(anyCollection());
        verify(reservationRepository).saveAll(anyCollection());
    }

    @Test
    void confirm_codFlowWithoutPriorReservation_directlyDeductsStockAndCreatesConfirmedReservation() {
        ProductVariant v1 = buildVariant(1L, "SKU-1", 20, 5); // available = 15

        when(reservationRepository.findByOrderIdForUpdate(201L)).thenReturn(List.of());
        when(variantRepository.findAllByIdInForUpdate(List.of(1L))).thenReturn(List.of(v1));

        InventoryOperationRequest request = new InventoryOperationRequest(
                201L,
                List.of(new InventoryItemRequest(1L, 3))
        );

        inventoryService.confirm(request);

        assertThat(v1.getStockQuantity()).isEqualTo(17);
        assertThat(v1.getReservedQuantity()).isEqualTo(5);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<InventoryReservation>> captor = ArgumentCaptor.forClass(List.class);
        verify(reservationRepository).saveAll(captor.capture());
        List<InventoryReservation> saved = captor.getValue();
        assertThat(saved).hasSize(1);
        assertThat(saved.get(0).getOrderId()).isEqualTo(201L);
        assertThat(saved.get(0).getVariantId()).isEqualTo(1L);
        assertThat(saved.get(0).getQuantity()).isEqualTo(3);
        assertThat(saved.get(0).getStatus()).isEqualTo(ReservationStatus.CONFIRMED);
    }

    @Test
    void confirm_codFlowInsufficientAvailableStock_throwsConflictAndLeavesStockUnchanged() {
        ProductVariant v1 = buildVariant(1L, "SKU-1", 10, 8); // available = 2

        when(reservationRepository.findByOrderIdForUpdate(202L)).thenReturn(List.of());
        when(variantRepository.findAllByIdInForUpdate(List.of(1L))).thenReturn(List.of(v1));

        InventoryOperationRequest request = new InventoryOperationRequest(
                202L,
                List.of(new InventoryItemRequest(1L, 5))
        );

        assertThatThrownBy(() -> inventoryService.confirm(request))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));

        assertThat(v1.getStockQuantity()).isEqualTo(10);
        assertThat(v1.getReservedQuantity()).isEqualTo(8);
        verify(variantRepository, never()).saveAll(any());
        verify(reservationRepository, never()).saveAll(any());
    }

    @Test
    void confirm_alreadyConfirmed_isIdempotent() {
        InventoryReservation existing = new InventoryReservation();
        existing.setId(11L);
        existing.setOrderId(203L);
        existing.setVariantId(1L);
        existing.setQuantity(2);
        existing.setStatus(ReservationStatus.CONFIRMED);

        when(reservationRepository.findByOrderIdForUpdate(203L)).thenReturn(List.of(existing));

        inventoryService.confirm(new InventoryOperationRequest(203L, List.of(new InventoryItemRequest(1L, 2))));

        verify(variantRepository, never()).findAllByIdInForUpdate(any());
        verify(variantRepository, never()).saveAll(any());
        verify(reservationRepository, never()).saveAll(any());
    }

    @Test
    void handleOrderCancelled_reservedMode_releasesReservedQuantityAndIgnoresDuplicate() {
        ProductVariant v1 = buildVariant(1L, "SKU-1", 20, 5);

        InventoryReservation existing = new InventoryReservation();
        existing.setId(20L);
        existing.setOrderId(300L);
        existing.setVariantId(1L);
        existing.setQuantity(5);
        existing.setStatus(ReservationStatus.RESERVED);

        when(reservationRepository.findByOrderIdForUpdate(300L)).thenReturn(List.of(existing));
        when(variantRepository.findAllByIdInForUpdate(List.of(1L))).thenReturn(List.of(v1));

        OrderCancelledEventPayload payload = new OrderCancelledEventPayload(
                300L,
                "RESERVED",
                List.of(new InventoryItemRequest(1L, 5))
        );

        // First delivery
        inventoryService.handleOrderCancelled(payload);

        assertThat(v1.getStockQuantity()).isEqualTo(20);
        assertThat(v1.getReservedQuantity()).isEqualTo(0);
        assertThat(existing.getStatus()).isEqualTo(ReservationStatus.RELEASED);

        // Duplicate delivery -> must be idempotent (no second subtraction)
        inventoryService.handleOrderCancelled(payload);

        assertThat(v1.getStockQuantity()).isEqualTo(20);
        assertThat(v1.getReservedQuantity()).isEqualTo(0);
        verify(variantRepository).saveAll(anyCollection());
        verify(reservationRepository).saveAll(anyCollection());
    }

    @Test
    void handleOrderCancelled_confirmedMode_restocksStockQuantityAndIgnoresDuplicate() {
        ProductVariant v1 = buildVariant(1L, "SKU-1", 15, 0);

        InventoryReservation existing = new InventoryReservation();
        existing.setId(21L);
        existing.setOrderId(301L);
        existing.setVariantId(1L);
        existing.setQuantity(4);
        existing.setStatus(ReservationStatus.CONFIRMED);

        when(reservationRepository.findByOrderIdForUpdate(301L)).thenReturn(List.of(existing));
        when(variantRepository.findAllByIdInForUpdate(List.of(1L))).thenReturn(List.of(v1));

        OrderCancelledEventPayload payload = new OrderCancelledEventPayload(
                301L,
                "CONFIRMED",
                List.of(new InventoryItemRequest(1L, 4))
        );

        // First delivery
        inventoryService.handleOrderCancelled(payload);

        assertThat(v1.getStockQuantity()).isEqualTo(19);
        assertThat(v1.getReservedQuantity()).isEqualTo(0);
        assertThat(existing.getStatus()).isEqualTo(ReservationStatus.RESTOCKED);

        // Duplicate delivery -> must be idempotent (no double restock)
        inventoryService.handleOrderCancelled(payload);

        assertThat(v1.getStockQuantity()).isEqualTo(19);
        assertThat(v1.getReservedQuantity()).isEqualTo(0);
        verify(variantRepository).saveAll(anyCollection());
        verify(reservationRepository).saveAll(anyCollection());
    }
}
