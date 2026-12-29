package com.shopmini.order.service;

import com.shopmini.common.event.EventEnvelope;
import com.shopmini.common.event.ShopEvents;
import com.shopmini.common.exception.AppException;
import com.shopmini.order.client.CartClient;
import com.shopmini.order.client.CatalogClient;
import com.shopmini.order.client.PaymentClient;
import com.shopmini.order.dto.CartDto;
import com.shopmini.order.dto.CartItemDto;
import com.shopmini.order.dto.CatalogVariantDto;
import com.shopmini.order.dto.CreateOrderItemRequest;
import com.shopmini.order.dto.CreateOrderRequest;
import com.shopmini.order.dto.InventoryItemPayload;
import com.shopmini.order.dto.OrderCancelledEventPayload;
import com.shopmini.order.dto.OrderCreatedEventPayload;
import com.shopmini.order.dto.OrderResponse;
import com.shopmini.order.dto.OrderStatusChangedEventPayload;
import com.shopmini.order.dto.PagedResponse;
import com.shopmini.order.dto.PaymentCompletedEventPayload;
import com.shopmini.order.dto.PaymentCreateRequest;
import com.shopmini.order.dto.PaymentCreateResponse;
import com.shopmini.order.dto.PaymentFailedEventPayload;
import com.shopmini.order.entity.Coupon;
import com.shopmini.order.entity.Order;
import com.shopmini.order.entity.OrderItem;
import com.shopmini.order.entity.OrderStatus;
import com.shopmini.order.entity.PaymentMethod;
import com.shopmini.order.repository.CouponRepository;
import com.shopmini.order.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final DateTimeFormatter ORDER_DATE_FMT = DateTimeFormatter.BASIC_ISO_DATE;

    private final OrderRepository orderRepository;
    private final CouponRepository couponRepository;
    private final CouponService couponService;
    private final CatalogClient catalogClient;
    private final CartClient cartClient;
    private final PaymentClient paymentClient;
    private final RabbitTemplate rabbitTemplate;

    public OrderService(
            OrderRepository orderRepository,
            CouponRepository couponRepository,
            CouponService couponService,
            CatalogClient catalogClient,
            CartClient cartClient,
            PaymentClient paymentClient,
            RabbitTemplate rabbitTemplate
    ) {
        this.orderRepository = orderRepository;
        this.couponRepository = couponRepository;
        this.couponService = couponService;
        this.catalogClient = catalogClient;
        this.cartClient = cartClient;
        this.paymentClient = paymentClient;
        this.rabbitTemplate = rabbitTemplate;
    }

    @Transactional
    public OrderResponse createOrder(Long userId, CreateOrderRequest request) {
        boolean checkoutFromCart = request.items() == null || request.items().isEmpty();
        List<OrderItem> orderItems = resolveOrderItems(userId, request.items());
        if (orderItems.isEmpty()) {
            throw AppException.badRequest("Giỏ hàng trống, không thể tạo đơn hàng");
        }

        BigDecimal subtotal = orderItems.stream()
                .map(OrderItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(0, RoundingMode.HALF_UP);

        Coupon appliedCoupon = null;
        BigDecimal discountAmount = BigDecimal.ZERO;
        if (request.couponCode() != null && !request.couponCode().isBlank()) {
            CouponService.AppliedCoupon applied = couponService.validateAndLockCoupon(request.couponCode(), subtotal);
            appliedCoupon = applied.coupon();
            discountAmount = applied.discountAmount();
        }
        BigDecimal finalAmount = subtotal.subtract(discountAmount).max(BigDecimal.ZERO).setScale(0, RoundingMode.HALF_UP);

        Order order = new Order();
        order.setOrderCode(generateOrderCode());
        order.setUserId(userId);
        order.setPaymentMethod(request.paymentMethod());
        order.setStatus(request.paymentMethod() == PaymentMethod.COD
                ? OrderStatus.CONFIRMED
                : OrderStatus.PENDING_PAYMENT);
        order.setSubtotal(subtotal);
        order.setDiscountAmount(discountAmount);
        order.setFinalAmount(finalAmount);
        order.setCouponCode(appliedCoupon != null ? appliedCoupon.getCode() : null);
        order.setShippingName(request.shippingName().trim());
        order.setShippingPhone(request.shippingPhone().trim());
        order.setShippingAddress(request.shippingAddress().trim());
        order.setNote(request.note());
        for (OrderItem item : orderItems) {
            order.addItem(item);
        }

        Order savedOrder = orderRepository.save(order);

        List<InventoryItemPayload> inventoryItems = toInventoryItems(savedOrder);
        if (savedOrder.getPaymentMethod() == PaymentMethod.COD) {
            catalogClient.confirmInventory(savedOrder.getId(), inventoryItems);
        } else {
            catalogClient.reserveInventory(savedOrder.getId(), inventoryItems);
        }

        if (appliedCoupon != null) {
            appliedCoupon.setUsedCount(appliedCoupon.getUsedCount() + 1);
            couponRepository.save(appliedCoupon);
        }

        PaymentCreateResponse payment = createPaymentOrCompensate(savedOrder, inventoryItems);
        if (payment != null) {
            savedOrder.setPaymentId(payment.id());
            savedOrder.setPaymentStatus(payment.status());
            savedOrder.setPaymentUrl(payment.paymentUrl());
            savedOrder = orderRepository.save(savedOrder);
        }

        if (checkoutFromCart) {
            clearCartBestEffort(userId);
        }

        publishOrderCreated(savedOrder);
        return OrderResponse.from(savedOrder);
    }

    @Transactional(readOnly = true)
    public PagedResponse<OrderResponse> getUserOrders(Long userId, Pageable pageable) {
        Page<Order> page = orderRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        return PagedResponse.from(page, OrderResponse::from);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderById(Long orderId, Long requesterUserId, boolean isAdmin) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy đơn hàng"));
        if (!isAdmin && !order.getUserId().equals(requesterUserId)) {
            throw AppException.forbidden("Bạn không có quyền xem đơn hàng này");
        }
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse cancelOrder(Long orderId, Long requesterUserId, boolean isAdmin, String reason) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy đơn hàng"));

        if (!isAdmin && !order.getUserId().equals(requesterUserId)) {
            throw AppException.forbidden("Bạn không có quyền hủy đơn hàng này");
        }

        OrderStatus currentStatus = order.getStatus();
        if (currentStatus != OrderStatus.PENDING_PAYMENT && currentStatus != OrderStatus.CONFIRMED) {
            throw AppException.badRequest("Không thể hủy đơn hàng ở trạng thái " + currentStatus);
        }

        String inventoryMode = currentStatus == OrderStatus.PENDING_PAYMENT ? "RESERVED" : "CONFIRMED";
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelReason(reason != null && !reason.isBlank() ? reason.trim() : "Người dùng hủy đơn hàng");
        Order saved = orderRepository.save(order);

        publishOrderCancelled(saved, inventoryMode);
        return OrderResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PagedResponse<OrderResponse> getAdminOrders(OrderStatus status, Pageable pageable) {
        Page<Order> page = status != null
                ? orderRepository.findByStatusOrderByCreatedAtDesc(status, pageable)
                : orderRepository.findAllByOrderByCreatedAtDesc(pageable);
        return PagedResponse.from(page, OrderResponse::from);
    }

    @Transactional
    public OrderResponse updateOrderStatus(Long orderId, OrderStatus newStatus, String reason) {
        if (newStatus == OrderStatus.CANCELLED) {
            return cancelOrder(orderId, null, true, reason != null && !reason.isBlank() ? reason : "Quản trị viên hủy đơn hàng");
        }

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy đơn hàng"));

        OrderStatus oldStatus = order.getStatus();
        if (!isValidAdminTransition(oldStatus, newStatus)) {
            throw AppException.badRequest("Không thể chuyển trạng thái đơn hàng từ " + oldStatus + " sang " + newStatus);
        }

        order.setStatus(newStatus);
        Order saved = orderRepository.save(order);
        publishOrderStatusChanged(saved, oldStatus, newStatus);
        return OrderResponse.from(saved);
    }

    @Transactional
    public void handlePaymentCompleted(PaymentCompletedEventPayload payload) {
        if (payload == null || payload.orderId() == null) {
            log.warn("Ignoring payment.completed event with missing orderId");
            return;
        }
        Order order = orderRepository.findByIdForUpdate(payload.orderId()).orElse(null);
        if (order == null) {
            log.warn("Order {} not found for payment.completed event", payload.orderId());
            return;
        }
        if (order.getStatus() == OrderStatus.CONFIRMED) {
            log.info("Order {} already CONFIRMED, ignoring duplicate payment.completed event", order.getId());
            return;
        }
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            log.warn("Order {} in status {} cannot transition to CONFIRMED on payment.completed", order.getId(), order.getStatus());
            return;
        }

        catalogClient.confirmInventory(order.getId(), toInventoryItems(order));

        OrderStatus oldStatus = order.getStatus();
        order.setStatus(OrderStatus.CONFIRMED);
        if (payload.paymentId() != null) {
            order.setPaymentId(payload.paymentId());
        }
        order.setPaymentStatus("PAID");
        Order saved = orderRepository.save(order);

        publishOrderStatusChanged(saved, oldStatus, OrderStatus.CONFIRMED);
    }

    @Transactional
    public void handlePaymentFailed(PaymentFailedEventPayload payload) {
        if (payload == null || payload.orderId() == null) {
            log.warn("Ignoring payment.failed event with missing orderId");
            return;
        }
        Order order = orderRepository.findByIdForUpdate(payload.orderId()).orElse(null);
        if (order == null) {
            log.warn("Order {} not found for payment.failed event", payload.orderId());
            return;
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            log.info("Order {} already CANCELLED, ignoring duplicate payment.failed event", order.getId());
            return;
        }
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            log.warn("Order {} in status {} cannot be cancelled on payment.failed", order.getId(), order.getStatus());
            return;
        }

        order.setStatus(OrderStatus.CANCELLED);
        if (payload.paymentId() != null) {
            order.setPaymentId(payload.paymentId());
        }
        order.setPaymentStatus("FAILED");
        order.setCancelReason(payload.reason() != null && !payload.reason().isBlank()
                ? payload.reason()
                : "Thanh toán thất bại");
        Order saved = orderRepository.save(order);

        publishOrderCancelled(saved, "RESERVED");
    }

    private List<OrderItem> resolveOrderItems(Long userId, List<CreateOrderItemRequest> requestedItems) {
        if (requestedItems == null || requestedItems.isEmpty()) {
            CartDto cart = cartClient.getCart(userId);
            if (cart == null || cart.items() == null || cart.items().isEmpty()) {
                return List.of();
            }
            List<OrderItem> items = new ArrayList<>();
            for (CartItemDto cartItem : cart.items()) {
                BigDecimal unitPrice = cartItem.unitPrice().setScale(0, RoundingMode.HALF_UP);
                BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(cartItem.quantity())).setScale(0, RoundingMode.HALF_UP);
                OrderItem item = new OrderItem();
                item.setShopId(cartItem.shopId() != null ? cartItem.shopId() : 1L);
                item.setProductId(cartItem.productId());
                item.setVariantId(cartItem.variantId());
                item.setProductName(cartItem.productName());
                item.setSku(cartItem.sku());
                item.setVariantName(cartItem.variantName());
                item.setImageUrl(cartItem.imageUrl());
                item.setUnitPrice(unitPrice);
                item.setQuantity(cartItem.quantity());
                item.setLineTotal(lineTotal);
                items.add(item);
            }
            return items;
        }

        Map<Long, Integer> mergedQuantities = new LinkedHashMap<>();
        for (CreateOrderItemRequest reqItem : requestedItems) {
            mergedQuantities.merge(reqItem.variantId(), reqItem.quantity(), Math::addExact);
        }

        List<OrderItem> items = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : mergedQuantities.entrySet()) {
            CatalogVariantDto variant = catalogClient.getVariant(entry.getKey());
            if (!variant.active()) {
                throw AppException.badRequest("Sản phẩm " + variant.productName() + " hiện không còn kinh doanh");
            }
            int qty = entry.getValue();
            BigDecimal unitPrice = variant.price().setScale(0, RoundingMode.HALF_UP);
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(qty)).setScale(0, RoundingMode.HALF_UP);

            OrderItem item = new OrderItem();
            item.setShopId(variant.shopId() != null ? variant.shopId() : 1L);
            item.setProductId(variant.productId());
            item.setVariantId(variant.variantId());
            item.setProductName(variant.productName());
            item.setSku(variant.sku());
            item.setVariantName(variant.variantName());
            item.setImageUrl(variant.imageUrl());
            item.setUnitPrice(unitPrice);
            item.setQuantity(qty);
            item.setLineTotal(lineTotal);
            items.add(item);
        }
        return items;
    }

    private PaymentCreateResponse createPaymentOrCompensate(Order order, List<InventoryItemPayload> inventoryItems) {
        PaymentCreateRequest paymentRequest = new PaymentCreateRequest(
                order.getId(),
                order.getUserId(),
                order.getFinalAmount(),
                order.getPaymentMethod().name()
        );
        try {
            return paymentClient.createPayment(paymentRequest);
        } catch (RuntimeException ex) {
            try {
                if (order.getPaymentMethod() == PaymentMethod.ONLINE) {
                    catalogClient.releaseInventory(order.getId(), inventoryItems);
                } else {
                    catalogClient.restockInventory(order.getId(), inventoryItems);
                }
            } catch (Exception compEx) {
                log.error("Failed to compensate inventory for order {} after payment creation failure",
                        order.getId(), compEx);
            }
            throw ex;
        }
    }

    private void clearCartBestEffort(Long userId) {
        try {
            cartClient.clearCart(userId);
        } catch (Exception ex) {
            log.warn("Best-effort cart clear failed for user {}: {}", userId, ex.getMessage());
        }
    }

    private boolean isValidAdminTransition(OrderStatus oldStatus, OrderStatus newStatus) {
        return switch (oldStatus) {
            case CONFIRMED -> newStatus == OrderStatus.PROCESSING;
            case PROCESSING -> newStatus == OrderStatus.SHIPPED;
            case SHIPPED -> newStatus == OrderStatus.DELIVERED;
            default -> false;
        };
    }

    private List<InventoryItemPayload> toInventoryItems(Order order) {
        return order.getItems().stream()
                .map(item -> new InventoryItemPayload(item.getVariantId(), item.getQuantity()))
                .toList();
    }

    private void publishOrderCreated(Order order) {
        OrderCreatedEventPayload payload = new OrderCreatedEventPayload(
                order.getId(),
                order.getOrderCode(),
                order.getUserId(),
                order.getFinalAmount(),
                order.getPaymentMethod().name(),
                order.getStatus().name()
        );
        rabbitTemplate.convertAndSend(
                ShopEvents.EXCHANGE,
                ShopEvents.ORDER_CREATED,
                EventEnvelope.of(ShopEvents.ORDER_CREATED, payload)
        );
    }

    private void publishOrderCancelled(Order order, String inventoryMode) {
        OrderCancelledEventPayload payload = new OrderCancelledEventPayload(
                order.getId(),
                order.getUserId(),
                order.getOrderCode(),
                inventoryMode,
                order.getPaymentMethod().name(),
                toInventoryItems(order)
        );
        rabbitTemplate.convertAndSend(
                ShopEvents.EXCHANGE,
                ShopEvents.ORDER_CANCELLED,
                EventEnvelope.of(ShopEvents.ORDER_CANCELLED, payload)
        );
    }

    private void publishOrderStatusChanged(Order order, OrderStatus oldStatus, OrderStatus newStatus) {
        OrderStatusChangedEventPayload payload = new OrderStatusChangedEventPayload(
                order.getId(),
                order.getOrderCode(),
                order.getUserId(),
                oldStatus.name(),
                newStatus.name(),
                order.getPaymentMethod().name()
        );
        rabbitTemplate.convertAndSend(
                ShopEvents.EXCHANGE,
                ShopEvents.ORDER_STATUS_CHANGED,
                EventEnvelope.of(ShopEvents.ORDER_STATUS_CHANGED, payload)
        );
    }

    private String generateOrderCode() {
        String datePart = LocalDate.now(ZoneOffset.UTC).format(ORDER_DATE_FMT);
        String randomPart = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return "SM-" + datePart + "-" + randomPart;
    }
}
