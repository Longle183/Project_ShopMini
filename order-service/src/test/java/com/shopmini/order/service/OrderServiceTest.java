package com.shopmini.order.service;

import com.shopmini.common.event.EventEnvelope;
import com.shopmini.common.event.ShopEvents;
import com.shopmini.common.exception.AppException;
import com.shopmini.order.client.CartClient;
import com.shopmini.order.client.CatalogClient;
import com.shopmini.order.client.PaymentClient;
import com.shopmini.order.dto.CartDto;
import com.shopmini.order.dto.CartItemDto;
import com.shopmini.order.dto.CreateOrderRequest;
import com.shopmini.order.dto.InventoryItemPayload;
import com.shopmini.order.dto.OrderCancelledEventPayload;
import com.shopmini.order.dto.OrderCreatedEventPayload;
import com.shopmini.order.dto.OrderResponse;
import com.shopmini.order.dto.OrderStatusChangedEventPayload;
import com.shopmini.order.dto.PaymentCompletedEventPayload;
import com.shopmini.order.dto.PaymentCreateRequest;
import com.shopmini.order.dto.PaymentCreateResponse;
import com.shopmini.order.dto.PaymentFailedEventPayload;
import com.shopmini.order.entity.Coupon;
import com.shopmini.order.entity.DiscountType;
import com.shopmini.order.entity.Order;
import com.shopmini.order.entity.OrderItem;
import com.shopmini.order.entity.OrderStatus;
import com.shopmini.order.entity.PaymentMethod;
import com.shopmini.order.repository.CouponRepository;
import com.shopmini.order.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private CouponRepository couponRepository;

    @Mock
    private CatalogClient catalogClient;

    @Mock
    private CartClient cartClient;

    @Mock
    private PaymentClient paymentClient;

    @Mock
    private RabbitTemplate rabbitTemplate;

    private CouponService couponService;
    private OrderService orderService;

    @BeforeEach
    void setUp() {
        couponService = new CouponService(couponRepository);
        orderService = new OrderService(
                orderRepository,
                couponRepository,
                couponService,
                catalogClient,
                cartClient,
                paymentClient,
                rabbitTemplate
        );
    }

    private CartDto sampleCart(Long userId) {
        CartItemDto item1 = new CartItemDto(
                10L, 100L, 1L, "Áo Thun Cotton", "SKU-1", "Đen - Size L",
                "https://img.example/1.jpg", BigDecimal.valueOf(300_000), 2, BigDecimal.valueOf(600_000)
        );
        CartItemDto item2 = new CartItemDto(
                20L, 200L, 1L, "Quần Short", "SKU-2", "Xám - Size M",
                "https://img.example/2.jpg", BigDecimal.valueOf(400_000), 1, BigDecimal.valueOf(400_000)
        );
        return new CartDto(userId, List.of(item1, item2), 3, BigDecimal.valueOf(1_000_000));
    }

    private Order sampleOrder(Long orderId, Long userId, OrderStatus status, PaymentMethod paymentMethod) {
        Order order = new Order();
        order.setId(orderId);
        order.setOrderCode("SM-20261229-ABC123");
        order.setUserId(userId);
        order.setStatus(status);
        order.setPaymentMethod(paymentMethod);
        order.setSubtotal(BigDecimal.valueOf(1_000_000));
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setFinalAmount(BigDecimal.valueOf(1_000_000));
        order.setShippingName("Nguyễn Văn A");
        order.setShippingPhone("0901234567");
        order.setShippingAddress("123 Lê Lợi, Q.1, TP.HCM");

        OrderItem item = new OrderItem();
        item.setShopId(1L);
        item.setProductId(100L);
        item.setVariantId(10L);
        item.setProductName("Áo Thun Cotton");
        item.setSku("SKU-1");
        item.setVariantName("Đen - Size L");
        item.setUnitPrice(BigDecimal.valueOf(500_000));
        item.setQuantity(2);
        item.setLineTotal(BigDecimal.valueOf(1_000_000));
        order.addItem(item);
        return order;
    }

    @Test
    @SuppressWarnings("unchecked")
    void createOrder_codCheckout_confirmsInventoryClearsCartCreatesPaymentAndPublishesEvent() {
        Long userId = 5L;
        when(cartClient.getCart(userId)).thenReturn(sampleCart(userId));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order saved = invocation.getArgument(0);
            if (saved.getId() == null) {
                saved.setId(101L);
            }
            return saved;
        });
        when(paymentClient.createPayment(any(PaymentCreateRequest.class))).thenReturn(
                new PaymentCreateResponse(501L, 101L, BigDecimal.valueOf(1_000_000), "COD", "PENDING", null)
        );

        CreateOrderRequest request = new CreateOrderRequest(
                "Nguyễn Văn A",
                "0901234567",
                "123 Lê Lợi, Q.1, TP.HCM",
                "Giao giờ hành chính",
                PaymentMethod.COD,
                null,
                null
        );

        OrderResponse response = orderService.createOrder(userId, request);

        assertThat(response.id()).isEqualTo(101L);
        assertThat(response.status()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(response.subtotal()).isEqualByComparingTo("1000000");
        assertThat(response.discountAmount()).isEqualByComparingTo("0");
        assertThat(response.finalAmount()).isEqualByComparingTo("1000000");
        assertThat(response.paymentId()).isEqualTo(501L);
        assertThat(response.items()).hasSize(2);
        assertThat(response.items().get(0).shopId()).isEqualTo(1L);

        verify(catalogClient).confirmInventory(eq(101L), anyList());
        verify(catalogClient, never()).reserveInventory(any(), anyList());
        verify(cartClient).clearCart(userId);
        verify(paymentClient).createPayment(new PaymentCreateRequest(101L, userId, BigDecimal.valueOf(1_000_000), "COD"));

        ArgumentCaptor<EventEnvelope<OrderCreatedEventPayload>> captor = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(rabbitTemplate).convertAndSend(eq(ShopEvents.EXCHANGE), eq(ShopEvents.ORDER_CREATED), captor.capture());
        OrderCreatedEventPayload payload = captor.getValue().payload();
        assertThat(payload.orderId()).isEqualTo(101L);
        assertThat(payload.userId()).isEqualTo(userId);
        assertThat(payload.finalAmount()).isEqualByComparingTo("1000000");
        assertThat(payload.paymentMethod()).isEqualTo("COD");
        assertThat(payload.status()).isEqualTo("CONFIRMED");
    }

    @Test
    void createOrder_onlineCheckoutWithPercentageAndFixedCoupon_reservesInventoryAndAppliesDiscount() {
        Long userId = 6L;
        when(cartClient.getCart(userId)).thenReturn(sampleCart(userId));

        Coupon percentageCoupon = new Coupon();
        percentageCoupon.setId(1L);
        percentageCoupon.setCode("SHOPMINI10");
        percentageCoupon.setDiscountType(DiscountType.PERCENTAGE);
        percentageCoupon.setDiscountValue(BigDecimal.valueOf(10));
        percentageCoupon.setMinOrderAmount(BigDecimal.valueOf(500_000));
        percentageCoupon.setMaxDiscountAmount(BigDecimal.valueOf(80_000));
        percentageCoupon.setUsageLimit(100);
        percentageCoupon.setUsedCount(0);
        percentageCoupon.setValidFrom(Instant.now().minus(1, ChronoUnit.DAYS));
        percentageCoupon.setValidTo(Instant.now().plus(30, ChronoUnit.DAYS));
        percentageCoupon.setActive(true);

        when(couponRepository.findByCodeIgnoreCaseForUpdate("SHOPMINI10")).thenReturn(Optional.of(percentageCoupon));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order saved = invocation.getArgument(0);
            if (saved.getId() == null) {
                saved.setId(202L);
            }
            return saved;
        });
        when(paymentClient.createPayment(any(PaymentCreateRequest.class))).thenReturn(
                new PaymentCreateResponse(601L, 202L, BigDecimal.valueOf(920_000), "ONLINE", "PENDING", "https://pay.local/202")
        );

        CreateOrderRequest request = new CreateOrderRequest(
                "Trần Thị B",
                "0912345678",
                "456 Hai Bà Trưng, Q.3, TP.HCM",
                null,
                PaymentMethod.ONLINE,
                "SHOPMINI10",
                null
        );

        OrderResponse response = orderService.createOrder(userId, request);

        assertThat(response.status()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        assertThat(response.subtotal()).isEqualByComparingTo("1000000");
        assertThat(response.discountAmount()).isEqualByComparingTo("80000");
        assertThat(response.finalAmount()).isEqualByComparingTo("920000");
        assertThat(response.paymentId()).isEqualTo(601L);
        assertThat(response.paymentStatus()).isEqualTo("PENDING");
        assertThat(response.paymentUrl()).isEqualTo("https://pay.local/202");
        assertThat(percentageCoupon.getUsedCount()).isEqualTo(1);

        verify(catalogClient).reserveInventory(eq(202L), anyList());
        verify(catalogClient, never()).confirmInventory(any(), anyList());

        // Also verify fixed coupon calculation
        Coupon fixedCoupon = new Coupon();
        fixedCoupon.setId(2L);
        fixedCoupon.setCode("GIAM50K");
        fixedCoupon.setDiscountType(DiscountType.FIXED);
        fixedCoupon.setDiscountValue(BigDecimal.valueOf(50_000));
        fixedCoupon.setMinOrderAmount(BigDecimal.valueOf(300_000));
        fixedCoupon.setUsageLimit(50);
        fixedCoupon.setUsedCount(0);
        fixedCoupon.setActive(true);

        when(couponRepository.findByCodeIgnoreCase("GIAM50K")).thenReturn(Optional.of(fixedCoupon));
        var fixedValidation = couponService.validateCoupon("GIAM50K", BigDecimal.valueOf(1_000_000));
        assertThat(fixedValidation.valid()).isTrue();
        assertThat(fixedValidation.discountAmount()).isEqualByComparingTo("50000");
        assertThat(fixedValidation.finalAmount()).isEqualByComparingTo("950000");
    }

    @Test
    @SuppressWarnings("unchecked")
    void cancelOrder_pendingPaymentEmitsReserved_confirmedEmitsConfirmed_shippedAndDeliveredThrow400() {
        Order pendingOrder = sampleOrder(301L, 7L, OrderStatus.PENDING_PAYMENT, PaymentMethod.ONLINE);
        when(orderRepository.findByIdForUpdate(301L)).thenReturn(Optional.of(pendingOrder));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse cancelledPending = orderService.cancelOrder(301L, 7L, false, "Đổi ý");
        assertThat(cancelledPending.status()).isEqualTo(OrderStatus.CANCELLED);

        ArgumentCaptor<EventEnvelope<OrderCancelledEventPayload>> captor1 = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(rabbitTemplate).convertAndSend(eq(ShopEvents.EXCHANGE), eq(ShopEvents.ORDER_CANCELLED), captor1.capture());
        assertThat(captor1.getValue().payload().inventoryMode()).isEqualTo("RESERVED");
        assertThat(captor1.getValue().payload().orderId()).isEqualTo(301L);
        assertThat(captor1.getValue().payload().items()).containsExactly(new InventoryItemPayload(10L, 2));

        Order confirmedOrder = sampleOrder(302L, 7L, OrderStatus.CONFIRMED, PaymentMethod.COD);
        when(orderRepository.findByIdForUpdate(302L)).thenReturn(Optional.of(confirmedOrder));

        OrderResponse cancelledConfirmed = orderService.cancelOrder(302L, 7L, false, "Đặt nhầm");
        assertThat(cancelledConfirmed.status()).isEqualTo(OrderStatus.CANCELLED);

        ArgumentCaptor<EventEnvelope<OrderCancelledEventPayload>> captor2 = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(rabbitTemplate, times(2)).convertAndSend(eq(ShopEvents.EXCHANGE), eq(ShopEvents.ORDER_CANCELLED), captor2.capture());
        assertThat(captor2.getAllValues().get(1).payload().inventoryMode()).isEqualTo("CONFIRMED");

        Order shippedOrder = sampleOrder(303L, 7L, OrderStatus.SHIPPED, PaymentMethod.COD);
        when(orderRepository.findByIdForUpdate(303L)).thenReturn(Optional.of(shippedOrder));
        assertThatThrownBy(() -> orderService.cancelOrder(303L, 7L, false, "Hủy muộn"))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        Order deliveredOrder = sampleOrder(304L, 7L, OrderStatus.DELIVERED, PaymentMethod.COD);
        when(orderRepository.findByIdForUpdate(304L)).thenReturn(Optional.of(deliveredOrder));
        assertThatThrownBy(() -> orderService.cancelOrder(304L, 7L, false, "Hủy sau giao"))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    @SuppressWarnings("unchecked")
    void handlePaymentCompleted_transitionsToConfirmedOnce_duplicateDeliveryIsIgnored() {
        Order order = sampleOrder(401L, 8L, OrderStatus.PENDING_PAYMENT, PaymentMethod.ONLINE);
        when(orderRepository.findByIdForUpdate(401L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentCompletedEventPayload payload = new PaymentCompletedEventPayload(401L, 901L);

        // First delivery: PENDING_PAYMENT -> CONFIRMED
        orderService.handlePaymentCompleted(payload);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        verify(catalogClient, times(1)).confirmInventory(eq(401L), anyList());
        ArgumentCaptor<EventEnvelope<OrderStatusChangedEventPayload>> captor = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(rabbitTemplate, times(1)).convertAndSend(eq(ShopEvents.EXCHANGE), eq(ShopEvents.ORDER_STATUS_CHANGED), captor.capture());
        assertThat(captor.getValue().payload().oldStatus()).isEqualTo("PENDING_PAYMENT");
        assertThat(captor.getValue().payload().newStatus()).isEqualTo("CONFIRMED");

        // Duplicate delivery on already CONFIRMED order: must be ignored idempotently
        orderService.handlePaymentCompleted(payload);

        verify(catalogClient, times(1)).confirmInventory(eq(401L), anyList());
        verify(rabbitTemplate, times(1)).convertAndSend(eq(ShopEvents.EXCHANGE), eq(ShopEvents.ORDER_STATUS_CHANGED), any(EventEnvelope.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void handlePaymentFailed_transitionsToCancelledAndEmitsOrderCancelledReserved() {
        Order order = sampleOrder(501L, 9L, OrderStatus.PENDING_PAYMENT, PaymentMethod.ONLINE);
        when(orderRepository.findByIdForUpdate(501L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentFailedEventPayload payload = new PaymentFailedEventPayload(501L, 902L, "Hết hạn thanh toán");

        orderService.handlePaymentFailed(payload);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.getCancelReason()).isEqualTo("Hết hạn thanh toán");

        ArgumentCaptor<EventEnvelope<OrderCancelledEventPayload>> captor = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(rabbitTemplate, times(1)).convertAndSend(eq(ShopEvents.EXCHANGE), eq(ShopEvents.ORDER_CANCELLED), captor.capture());
        assertThat(captor.getValue().payload().inventoryMode()).isEqualTo("RESERVED");
        assertThat(captor.getValue().payload().orderId()).isEqualTo(501L);

        // Duplicate failure delivery is ignored idempotently
        orderService.handlePaymentFailed(payload);
        verify(rabbitTemplate, times(1)).convertAndSend(eq(ShopEvents.EXCHANGE), eq(ShopEvents.ORDER_CANCELLED), any(EventEnvelope.class));
    }

    @Test
    void createOrder_paymentCreationFails_compensatesInventoryAndDoesNotClearCart() {
        Long userId = 10L;
        when(cartClient.getCart(userId)).thenReturn(sampleCart(userId));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order saved = invocation.getArgument(0);
            if (saved.getId() == null) {
                saved.setId(601L);
            }
            return saved;
        });
        when(paymentClient.createPayment(any(PaymentCreateRequest.class)))
                .thenThrow(new AppException(HttpStatus.SERVICE_UNAVAILABLE, "Dịch vụ thanh toán không khả dụng"));

        CreateOrderRequest request = new CreateOrderRequest(
                "Lê Văn C",
                "0988777666",
                "789 Cách Mạng Tháng 8, Q.10, TP.HCM",
                null,
                PaymentMethod.ONLINE,
                null,
                null
        );

        assertThatThrownBy(() -> orderService.createOrder(userId, request))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));

        verify(catalogClient).reserveInventory(eq(601L), anyList());
        verify(catalogClient).releaseInventory(eq(601L), anyList());
        verify(cartClient, never()).clearCart(any());
        verify(rabbitTemplate, never()).convertAndSend(any(String.class), any(String.class), any(Object.class));
    }
}
