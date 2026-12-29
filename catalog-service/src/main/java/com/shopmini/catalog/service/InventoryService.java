package com.shopmini.catalog.service;

import com.shopmini.catalog.dto.InternalVariantResponse;
import com.shopmini.catalog.dto.InventoryItemRequest;
import com.shopmini.catalog.dto.InventoryOperationRequest;
import com.shopmini.catalog.dto.OrderCancelledEventPayload;
import com.shopmini.catalog.entity.InventoryReservation;
import com.shopmini.catalog.entity.ProductVariant;
import com.shopmini.catalog.entity.ReservationStatus;
import com.shopmini.catalog.repository.InventoryReservationRepository;
import com.shopmini.catalog.repository.ProductVariantRepository;
import com.shopmini.common.exception.AppException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final ProductVariantRepository variantRepository;
    private final InventoryReservationRepository reservationRepository;

    public InventoryService(
            ProductVariantRepository variantRepository,
            InventoryReservationRepository reservationRepository
    ) {
        this.variantRepository = variantRepository;
        this.reservationRepository = reservationRepository;
    }

    @Transactional(readOnly = true)
    public InternalVariantResponse getInternalVariant(Long variantId) {
        ProductVariant variant = variantRepository.findWithProductById(variantId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy biến thể sản phẩm với mã: " + variantId));
        return InternalVariantResponse.from(variant);
    }

    @Transactional
    public void reserve(InventoryOperationRequest request) {
        List<InventoryReservation> existing = reservationRepository.findByOrderIdForUpdate(request.orderId());
        if (!existing.isEmpty()) {
            boolean allReserved = existing.stream().allMatch(r -> r.getStatus() == ReservationStatus.RESERVED);
            if (allReserved) {
                log.info("Order {} already has RESERVED inventory, skipping duplicate reserve", request.orderId());
                return;
            }
            throw AppException.conflict("Đơn hàng " + request.orderId() + " đã có trạng thái tồn kho khác, không thể giữ chỗ lại");
        }

        TreeMap<Long, Integer> qtyByVariant = aggregateAndSort(request.items());
        List<Long> sortedIds = new ArrayList<>(qtyByVariant.keySet());
        List<ProductVariant> variants = variantRepository.findAllByIdInForUpdate(sortedIds);
        Map<Long, ProductVariant> variantMap = toVariantMap(variants);

        // Validate every item before mutating any variant
        for (Map.Entry<Long, Integer> entry : qtyByVariant.entrySet()) {
            ProductVariant variant = requireVariant(variantMap, entry.getKey());
            if (!variant.isActive()) {
                throw AppException.conflict("Sản phẩm ngừng kinh doanh: " + variant.getSku());
            }
            int available = variant.getStockQuantity() - variant.getReservedQuantity();
            if (available < entry.getValue()) {
                throw AppException.conflict("Không đủ tồn kho cho sản phẩm " + variant.getSku()
                        + " (còn lại: " + Math.max(0, available) + ", yêu cầu: " + entry.getValue() + ")");
            }
        }

        List<InventoryReservation> reservations = new ArrayList<>(qtyByVariant.size());
        for (Map.Entry<Long, Integer> entry : qtyByVariant.entrySet()) {
            ProductVariant variant = variantMap.get(entry.getKey());
            variant.setReservedQuantity(variant.getReservedQuantity() + entry.getValue());

            InventoryReservation reservation = new InventoryReservation();
            reservation.setOrderId(request.orderId());
            reservation.setVariantId(entry.getKey());
            reservation.setQuantity(entry.getValue());
            reservation.setStatus(ReservationStatus.RESERVED);
            reservations.add(reservation);
        }

        variantRepository.saveAll(variants);
        reservationRepository.saveAll(reservations);
    }

    @Transactional
    public void confirm(InventoryOperationRequest request) {
        List<InventoryReservation> existing = reservationRepository.findByOrderIdForUpdate(request.orderId());
        if (!existing.isEmpty()) {
            boolean allConfirmed = existing.stream().allMatch(r -> r.getStatus() == ReservationStatus.CONFIRMED);
            if (allConfirmed) {
                log.info("Order {} inventory already CONFIRMED, skipping duplicate confirm", request.orderId());
                return;
            }

            List<InventoryReservation> reservedList = existing.stream()
                    .filter(r -> r.getStatus() == ReservationStatus.RESERVED)
                    .toList();
            if (reservedList.isEmpty()) {
                throw AppException.conflict("Đơn hàng " + request.orderId() + " đã bị hủy, không thể xác nhận tồn kho");
            }

            List<Long> sortedIds = reservedList.stream()
                    .map(InventoryReservation::getVariantId)
                    .distinct()
                    .sorted()
                    .toList();
            List<ProductVariant> variants = variantRepository.findAllByIdInForUpdate(sortedIds);
            Map<Long, ProductVariant> variantMap = toVariantMap(variants);

            for (InventoryReservation reservation : reservedList) {
                ProductVariant variant = requireVariant(variantMap, reservation.getVariantId());
                int qty = reservation.getQuantity();
                variant.setStockQuantity(Math.max(0, variant.getStockQuantity() - qty));
                variant.setReservedQuantity(Math.max(0, variant.getReservedQuantity() - qty));
                reservation.setStatus(ReservationStatus.CONFIRMED);
            }

            variantRepository.saveAll(variants);
            reservationRepository.saveAll(reservedList);
            return;
        }

        // COD flow: no prior reservation, directly deduct stockQuantity
        TreeMap<Long, Integer> qtyByVariant = aggregateAndSort(request.items());
        List<Long> sortedIds = new ArrayList<>(qtyByVariant.keySet());
        List<ProductVariant> variants = variantRepository.findAllByIdInForUpdate(sortedIds);
        Map<Long, ProductVariant> variantMap = toVariantMap(variants);

        for (Map.Entry<Long, Integer> entry : qtyByVariant.entrySet()) {
            ProductVariant variant = requireVariant(variantMap, entry.getKey());
            if (!variant.isActive()) {
                throw AppException.conflict("Sản phẩm ngừng kinh doanh: " + variant.getSku());
            }
            int available = variant.getStockQuantity() - variant.getReservedQuantity();
            if (available < entry.getValue()) {
                throw AppException.conflict("Không đủ tồn kho cho sản phẩm " + variant.getSku()
                        + " (còn lại: " + Math.max(0, available) + ", yêu cầu: " + entry.getValue() + ")");
            }
        }

        List<InventoryReservation> reservations = new ArrayList<>(qtyByVariant.size());
        for (Map.Entry<Long, Integer> entry : qtyByVariant.entrySet()) {
            ProductVariant variant = variantMap.get(entry.getKey());
            variant.setStockQuantity(variant.getStockQuantity() - entry.getValue());

            InventoryReservation reservation = new InventoryReservation();
            reservation.setOrderId(request.orderId());
            reservation.setVariantId(entry.getKey());
            reservation.setQuantity(entry.getValue());
            reservation.setStatus(ReservationStatus.CONFIRMED);
            reservations.add(reservation);
        }

        variantRepository.saveAll(variants);
        reservationRepository.saveAll(reservations);
    }

    @Transactional
    public void release(InventoryOperationRequest request) {
        List<InventoryReservation> existing = reservationRepository.findByOrderIdForUpdate(request.orderId());
        List<InventoryReservation> reservedList = existing.stream()
                .filter(r -> r.getStatus() == ReservationStatus.RESERVED)
                .toList();
        if (reservedList.isEmpty()) {
            log.info("Order {} has no RESERVED inventory to release (idempotent)", request.orderId());
            return;
        }

        List<Long> sortedIds = reservedList.stream()
                .map(InventoryReservation::getVariantId)
                .distinct()
                .sorted()
                .toList();
        List<ProductVariant> variants = variantRepository.findAllByIdInForUpdate(sortedIds);
        Map<Long, ProductVariant> variantMap = toVariantMap(variants);

        for (InventoryReservation reservation : reservedList) {
            ProductVariant variant = variantMap.get(reservation.getVariantId());
            if (variant != null) {
                variant.setReservedQuantity(Math.max(0, variant.getReservedQuantity() - reservation.getQuantity()));
            }
            reservation.setStatus(ReservationStatus.RELEASED);
        }

        variantRepository.saveAll(variants);
        reservationRepository.saveAll(reservedList);
    }

    @Transactional
    public void restock(InventoryOperationRequest request) {
        List<InventoryReservation> existing = reservationRepository.findByOrderIdForUpdate(request.orderId());
        List<InventoryReservation> confirmedList = existing.stream()
                .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED)
                .toList();
        if (confirmedList.isEmpty()) {
            log.info("Order {} has no CONFIRMED inventory to restock (idempotent)", request.orderId());
            return;
        }

        List<Long> sortedIds = confirmedList.stream()
                .map(InventoryReservation::getVariantId)
                .distinct()
                .sorted()
                .toList();
        List<ProductVariant> variants = variantRepository.findAllByIdInForUpdate(sortedIds);
        Map<Long, ProductVariant> variantMap = toVariantMap(variants);

        for (InventoryReservation reservation : confirmedList) {
            ProductVariant variant = variantMap.get(reservation.getVariantId());
            if (variant != null) {
                variant.setStockQuantity(variant.getStockQuantity() + reservation.getQuantity());
            }
            reservation.setStatus(ReservationStatus.RESTOCKED);
        }

        variantRepository.saveAll(variants);
        reservationRepository.saveAll(confirmedList);
    }

    @Transactional
    public void handleOrderCancelled(OrderCancelledEventPayload payload) {
        if (payload == null || payload.orderId() == null) {
            log.warn("Ignoring invalid order.cancelled payload: {}", payload);
            return;
        }

        InventoryOperationRequest request = new InventoryOperationRequest(payload.orderId(), payload.items());
        String mode = payload.inventoryMode();
        if ("RESERVED".equalsIgnoreCase(mode)) {
            release(request);
        } else if ("CONFIRMED".equalsIgnoreCase(mode)) {
            restock(request);
        } else {
            log.warn("Unknown inventoryMode '{}' for cancelled order {}, checking reservations", mode, payload.orderId());
            release(request);
            restock(request);
        }
    }

    private TreeMap<Long, Integer> aggregateAndSort(List<InventoryItemRequest> items) {
        TreeMap<Long, Integer> map = new TreeMap<>();
        if (items == null) {
            return map;
        }
        for (InventoryItemRequest item : items) {
            map.merge(item.variantId(), item.quantity(), Integer::sum);
        }
        return map;
    }

    private Map<Long, ProductVariant> toVariantMap(List<ProductVariant> variants) {
        return variants.stream().collect(Collectors.toMap(ProductVariant::getId, Function.identity()));
    }

    private ProductVariant requireVariant(Map<Long, ProductVariant> variantMap, Long variantId) {
        ProductVariant variant = variantMap.get(variantId);
        if (variant == null) {
            throw AppException.notFound("Không tìm thấy biến thể sản phẩm với mã: " + variantId);
        }
        return variant;
    }
}
