package com.shopmini.payment.service;

import com.shopmini.common.event.EventEnvelope;
import com.shopmini.common.event.ShopEvents;
import com.shopmini.common.exception.AppException;
import com.shopmini.payment.dto.CreatePaymentRequest;
import com.shopmini.payment.dto.OrderCancelledEventPayload;
import com.shopmini.payment.dto.OrderStatusChangedEventPayload;
import com.shopmini.payment.dto.PayOSWebhookRequest;
import com.shopmini.payment.dto.PaymentCompletedEventPayload;
import com.shopmini.payment.dto.PaymentFailedEventPayload;
import com.shopmini.payment.dto.PaymentResponse;
import com.shopmini.payment.entity.Payment;
import com.shopmini.payment.entity.PaymentMethod;
import com.shopmini.payment.entity.PaymentStatus;
import com.shopmini.payment.repository.PaymentRepository;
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
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    private static final String CHECKSUM_KEY = "test-payos-checksum-key";

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private RabbitTemplate rabbitTemplate;

    private PayOSSignatureVerifier signatureVerifier;
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        signatureVerifier = new PayOSSignatureVerifier(CHECKSUM_KEY);
        paymentService = new PaymentService(paymentRepository, rabbitTemplate, signatureVerifier, false);
    }

    @Test
    void createPayment_onlineMockMode_createsPendingPaymentWithMockUrlAndIsIdempotent() {
        CreatePaymentRequest req = new CreatePaymentRequest(101L, 10L, new BigDecimal("250000"), "ONLINE");
        when(paymentRepository.findByOrderId(101L)).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment p = invocation.getArgument(0);
            if (p.getId() == null) {
                p.setId(55L);
            }
            return p;
        });

        PaymentResponse created = paymentService.createPayment(req);

        assertThat(created.id()).isEqualTo(55L);
        assertThat(created.orderId()).isEqualTo(101L);
        assertThat(created.amount()).isEqualByComparingTo("250000");
        assertThat(created.paymentMethod()).isEqualTo("ONLINE");
        assertThat(created.status()).isEqualTo("PENDING");
        assertThat(created.paymentUrl()).isEqualTo("/orders?pay=55");

        // Second call is idempotent
        Payment existing = new Payment();
        existing.setId(55L);
        existing.setOrderId(101L);
        existing.setUserId(10L);
        existing.setAmount(new BigDecimal("250000"));
        existing.setPaymentMethod(PaymentMethod.ONLINE);
        existing.setStatus(PaymentStatus.PENDING);
        existing.setPaymentUrl("/orders?pay=55");
        when(paymentRepository.findByOrderId(101L)).thenReturn(Optional.of(existing));

        PaymentResponse duplicate = paymentService.createPayment(req);
        assertThat(duplicate.id()).isEqualTo(55L);
        assertThat(duplicate.paymentUrl()).isEqualTo("/orders?pay=55");
    }

    @Test
    void mockConfirm_transitionsPendingToPaidAndPublishesOnceIdempotently() {
        Payment payment = pendingOnlinePayment(1L, 100L, 7L, "300000");
        when(paymentRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse first = paymentService.mockConfirm(1L, 7L, false);

        assertThat(first.status()).isEqualTo("PAID");
        assertThat(first.paidAt()).isNotNull();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<EventEnvelope<PaymentCompletedEventPayload>> captor =
                ArgumentCaptor.forClass(EventEnvelope.class);
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(ShopEvents.EXCHANGE),
                eq(ShopEvents.PAYMENT_COMPLETED),
                captor.capture()
        );
        assertThat(captor.getValue().eventType()).isEqualTo(ShopEvents.PAYMENT_COMPLETED);
        assertThat(captor.getValue().payload().orderId()).isEqualTo(100L);
        assertThat(captor.getValue().payload().paymentId()).isEqualTo(1L);

        // Calling mockConfirm a second time is idempotent and does NOT re-publish
        PaymentResponse second = paymentService.mockConfirm(1L, 7L, false);
        assertThat(second.status()).isEqualTo("PAID");
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(ShopEvents.EXCHANGE),
                eq(ShopEvents.PAYMENT_COMPLETED),
                any(Object.class)
        );
    }

    @Test
    void mockConfirm_rejectsFailedPaymentWithBadRequest() {
        Payment payment = pendingOnlinePayment(2L, 102L, 7L, "150000");
        payment.setStatus(PaymentStatus.FAILED);
        when(paymentRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(payment));

        assertThatThrownBy(() -> paymentService.mockConfirm(2L, 7L, false))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        verify(rabbitTemplate, never()).convertAndSend(any(String.class), any(String.class), any(Object.class));
    }

    @Test
    void mockConfirm_rejectsWhenPayosEnabled() {
        PaymentService liveService = new PaymentService(paymentRepository, rabbitTemplate, signatureVerifier, true);

        assertThatThrownBy(() -> liveService.mockConfirm(1L, 7L, false))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void mockFail_transitionsPendingToFailedAndPublishesPaymentFailed() {
        Payment payment = pendingOnlinePayment(3L, 103L, 7L, "200000");
        when(paymentRepository.findByIdForUpdate(3L)).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse result = paymentService.mockFail(3L, 7L, false, "Thẻ không đủ số dư");

        assertThat(result.status()).isEqualTo("FAILED");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<EventEnvelope<PaymentFailedEventPayload>> captor =
                ArgumentCaptor.forClass(EventEnvelope.class);
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(ShopEvents.EXCHANGE),
                eq(ShopEvents.PAYMENT_FAILED),
                captor.capture()
        );
        assertThat(captor.getValue().payload().orderId()).isEqualTo(103L);
        assertThat(captor.getValue().payload().paymentId()).isEqualTo(3L);
        assertThat(captor.getValue().payload().reason()).isEqualTo("Thẻ không đủ số dư");

        // Second call is idempotent
        PaymentResponse second = paymentService.mockFail(3L, 7L, false, "Thẻ không đủ số dư");
        assertThat(second.status()).isEqualTo("FAILED");
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(ShopEvents.EXCHANGE),
                eq(ShopEvents.PAYMENT_FAILED),
                any(Object.class)
        );
    }

    @Test
    void handlePayOSWebhook_invalidSignatureThrows401AndNeverPublishesEvent() {
        PayOSWebhookRequest request = new PayOSWebhookRequest(
                200L,
                200L,
                new BigDecimal("500000"),
                "PAID",
                "00",
                "success",
                "PAYOS-REF-1",
                "invalid-hmac-signature"
        );

        assertThatThrownBy(() -> paymentService.handlePayOSWebhook(request))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));

        verify(paymentRepository, never()).save(any(Payment.class));
        verify(rabbitTemplate, never()).convertAndSend(any(String.class), any(String.class), any(Object.class));
    }

    @Test
    void handlePayOSWebhook_validSignatureMarksPaidAndPublishesCompletedEvent() {
        Payment payment = pendingOnlinePayment(10L, 200L, 9L, "500000");
        when(paymentRepository.findByOrderIdForUpdate(200L)).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Map<String, Object> signData = new LinkedHashMap<>();
        signData.put("orderCode", 200L);
        signData.put("amount", new BigDecimal("500000"));
        signData.put("code", "00");
        signData.put("status", "PAID");
        signData.put("reference", "PAYOS-REF-200");
        String validSignature = signatureVerifier.computeSignature(signData);

        PayOSWebhookRequest request = new PayOSWebhookRequest(
                200L,
                null,
                new BigDecimal("500000"),
                "PAID",
                "00",
                "success",
                "PAYOS-REF-200",
                validSignature
        );

        PaymentResponse response = paymentService.handlePayOSWebhook(request);

        assertThat(response.status()).isEqualTo("PAID");
        assertThat(response.paidAt()).isNotNull();
        assertThat(response.transactionRef()).isEqualTo("PAYOS-REF-200");
        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(ShopEvents.EXCHANGE),
                eq(ShopEvents.PAYMENT_COMPLETED),
                any(EventEnvelope.class)
        );
    }

    @Test
    void handleOrderStatusChanged_deliveredTransitionsCodPendingToPaid() {
        Payment codPayment = new Payment();
        codPayment.setId(20L);
        codPayment.setOrderId(300L);
        codPayment.setUserId(11L);
        codPayment.setAmount(new BigDecimal("180000"));
        codPayment.setPaymentMethod(PaymentMethod.COD);
        codPayment.setStatus(PaymentStatus.PENDING);

        when(paymentRepository.findByOrderIdForUpdate(300L)).thenReturn(Optional.of(codPayment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderStatusChangedEventPayload payload = new OrderStatusChangedEventPayload(
                300L, "SM-20261229-ABC123", 11L, "SHIPPED", "DELIVERED", "COD"
        );

        paymentService.handleOrderStatusChanged(payload);

        assertThat(codPayment.getStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(codPayment.getPaidAt()).isNotNull();
        verify(paymentRepository).save(codPayment);
    }

    @Test
    void handleOrderCancelled_paidBecomesRefundPendingAndPendingBecomesCancelled() {
        Payment paidOnline = pendingOnlinePayment(30L, 400L, 12L, "450000");
        paidOnline.setStatus(PaymentStatus.PAID);
        paidOnline.setPaidAt(Instant.now());

        when(paymentRepository.findByOrderIdForUpdate(400L)).thenReturn(Optional.of(paidOnline));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        paymentService.handleOrderCancelled(new OrderCancelledEventPayload(
                400L, 12L, "SM-20261229-AAA111", "CONFIRMED", "ONLINE"
        ));

        assertThat(paidOnline.getStatus()).isEqualTo(PaymentStatus.REFUND_PENDING);
        verify(paymentRepository).save(paidOnline);

        Payment pendingPayment = pendingOnlinePayment(31L, 401L, 12L, "120000");
        when(paymentRepository.findByOrderIdForUpdate(401L)).thenReturn(Optional.of(pendingPayment));

        paymentService.handleOrderCancelled(new OrderCancelledEventPayload(
                401L, 12L, "SM-20261229-BBB222", "RESERVED", "ONLINE"
        ));

        assertThat(pendingPayment.getStatus()).isEqualTo(PaymentStatus.CANCELLED);
        verify(paymentRepository).save(pendingPayment);
    }

    private Payment pendingOnlinePayment(Long id, Long orderId, Long userId, String amount) {
        Payment p = new Payment();
        p.setId(id);
        p.setOrderId(orderId);
        p.setUserId(userId);
        p.setAmount(new BigDecimal(amount));
        p.setPaymentMethod(PaymentMethod.ONLINE);
        p.setStatus(PaymentStatus.PENDING);
        p.setPaymentUrl("/orders?pay=" + id);
        return p;
    }
}
