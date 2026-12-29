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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Locale;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepository;
    private final RabbitTemplate rabbitTemplate;
    private final PayOSSignatureVerifier signatureVerifier;
    private final boolean payosEnabled;

    public PaymentService(
            PaymentRepository paymentRepository,
            RabbitTemplate rabbitTemplate,
            PayOSSignatureVerifier signatureVerifier,
            @Value("${app.payos.enabled:false}") boolean payosEnabled
    ) {
        this.paymentRepository = paymentRepository;
        this.rabbitTemplate = rabbitTemplate;
        this.signatureVerifier = signatureVerifier;
        this.payosEnabled = payosEnabled;
    }

    @Transactional
    public PaymentResponse createPayment(CreatePaymentRequest request) {
        Payment existing = paymentRepository.findByOrderId(request.orderId()).orElse(null);
        if (existing != null) {
            return PaymentResponse.from(existing);
        }

        PaymentMethod method = parsePaymentMethod(request.paymentMethod());
        BigDecimal normalizedAmount = request.amount().setScale(0, RoundingMode.HALF_UP);

        Payment payment = new Payment();
        payment.setOrderId(request.orderId());
        payment.setUserId(request.userId());
        payment.setAmount(normalizedAmount);
        payment.setPaymentMethod(method);
        payment.setStatus(PaymentStatus.PENDING);

        Payment saved = paymentRepository.save(payment);

        if (method == PaymentMethod.ONLINE && !payosEnabled) {
            saved.setPaymentUrl("/orders?pay=" + saved.getId());
            saved = paymentRepository.save(saved);
        }

        return PaymentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByOrderId(Long orderId, Long requesterUserId, boolean isAdmin) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy giao dịch thanh toán cho đơn hàng"));
        verifyOwnership(payment, requesterUserId, isAdmin);
        return PaymentResponse.from(payment);
    }

    @Transactional
    public PaymentResponse mockConfirm(Long paymentId, Long requesterUserId, boolean isAdmin) {
        if (payosEnabled) {
            throw AppException.badRequest("Chế độ thanh toán mô phỏng đang bị tắt");
        }

        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy giao dịch thanh toán"));
        verifyOwnership(payment, requesterUserId, isAdmin);

        if (payment.getStatus() == PaymentStatus.PAID) {
            return PaymentResponse.from(payment);
        }
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw AppException.badRequest("Không thể xác nhận thanh toán ở trạng thái " + payment.getStatus());
        }

        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(Instant.now());
        if (payment.getTransactionRef() == null || payment.getTransactionRef().isBlank()) {
            payment.setTransactionRef("MOCK-" + payment.getId());
        }
        Payment saved = paymentRepository.save(payment);

        publishPaymentCompleted(saved);
        return PaymentResponse.from(saved);
    }

    @Transactional
    public PaymentResponse mockFail(Long paymentId, Long requesterUserId, boolean isAdmin, String reason) {
        if (payosEnabled) {
            throw AppException.badRequest("Chế độ thanh toán mô phỏng đang bị tắt");
        }

        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy giao dịch thanh toán"));
        verifyOwnership(payment, requesterUserId, isAdmin);

        if (payment.getStatus() == PaymentStatus.FAILED) {
            return PaymentResponse.from(payment);
        }
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw AppException.badRequest("Không thể đánh dấu thất bại cho giao dịch ở trạng thái " + payment.getStatus());
        }

        payment.setStatus(PaymentStatus.FAILED);
        Payment saved = paymentRepository.save(payment);

        String resolvedReason = (reason != null && !reason.isBlank())
                ? reason.trim()
                : "Thanh toán mô phỏng thất bại";
        publishPaymentFailed(saved, resolvedReason);
        return PaymentResponse.from(saved);
    }

    @Transactional
    public PaymentResponse handlePayOSWebhook(PayOSWebhookRequest request) {
        if (request == null || !signatureVerifier.verifySignature(request.toSignableMap(), request.signature())) {
            throw AppException.unauthorized("Chữ ký webhook PayOS không hợp lệ");
        }

        Long orderId = request.resolvedOrderId();
        if (orderId == null) {
            throw AppException.badRequest("Thiếu mã đơn hàng trong webhook PayOS");
        }

        Payment payment = paymentRepository.findByOrderIdForUpdate(orderId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy giao dịch thanh toán cho đơn hàng"));

        boolean isSuccess = "00".equals(request.code()) || "PAID".equalsIgnoreCase(request.status());
        if (isSuccess) {
            if (payment.getStatus() == PaymentStatus.PAID) {
                return PaymentResponse.from(payment);
            }
            if (payment.getStatus() != PaymentStatus.PENDING) {
                throw AppException.badRequest("Không thể hoàn tất thanh toán ở trạng thái " + payment.getStatus());
            }
            payment.setStatus(PaymentStatus.PAID);
            payment.setPaidAt(Instant.now());
            if (request.reference() != null && !request.reference().isBlank()) {
                payment.setTransactionRef(request.reference().trim());
            }
            Payment saved = paymentRepository.save(payment);
            publishPaymentCompleted(saved);
            return PaymentResponse.from(saved);
        }

        if (payment.getStatus() == PaymentStatus.FAILED) {
            return PaymentResponse.from(payment);
        }
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw AppException.badRequest("Không thể đánh dấu thất bại cho giao dịch ở trạng thái " + payment.getStatus());
        }

        payment.setStatus(PaymentStatus.FAILED);
        Payment saved = paymentRepository.save(payment);
        String reason = (request.desc() != null && !request.desc().isBlank())
                ? request.desc().trim()
                : "Thanh toán PayOS thất bại";
        publishPaymentFailed(saved, reason);
        return PaymentResponse.from(saved);
    }

    @Transactional
    public void handleOrderStatusChanged(OrderStatusChangedEventPayload payload) {
        if (payload == null || payload.orderId() == null) {
            log.warn("Ignoring order.status.changed event with missing orderId");
            return;
        }
        if (!"DELIVERED".equalsIgnoreCase(payload.newStatus())) {
            return;
        }

        Payment payment = paymentRepository.findByOrderIdForUpdate(payload.orderId()).orElse(null);
        if (payment == null) {
            log.warn("Payment not found for order {} on DELIVERED event", payload.orderId());
            return;
        }
        if (payment.getPaymentMethod() == PaymentMethod.COD && payment.getStatus() == PaymentStatus.PENDING) {
            payment.setStatus(PaymentStatus.PAID);
            payment.setPaidAt(Instant.now());
            paymentRepository.save(payment);
            log.info("Marked COD payment {} for order {} as PAID on DELIVERED", payment.getId(), payload.orderId());
        }
    }

    @Transactional
    public void handleOrderCancelled(OrderCancelledEventPayload payload) {
        if (payload == null || payload.orderId() == null) {
            log.warn("Ignoring order.cancelled event with missing orderId");
            return;
        }

        Payment payment = paymentRepository.findByOrderIdForUpdate(payload.orderId()).orElse(null);
        if (payment == null) {
            log.warn("Payment not found for order {} on order.cancelled event", payload.orderId());
            return;
        }

        if (payment.getStatus() == PaymentStatus.PAID) {
            payment.setStatus(PaymentStatus.REFUND_PENDING);
            paymentRepository.save(payment);
            log.info("Transitioned PAID payment {} for order {} to REFUND_PENDING", payment.getId(), payload.orderId());
        } else if (payment.getStatus() == PaymentStatus.PENDING) {
            payment.setStatus(PaymentStatus.CANCELLED);
            paymentRepository.save(payment);
            log.info("Transitioned PENDING payment {} for order {} to CANCELLED", payment.getId(), payload.orderId());
        }
    }

    private PaymentMethod parsePaymentMethod(String method) {
        if (method == null || method.isBlank()) {
            throw AppException.badRequest("Phương thức thanh toán không hợp lệ");
        }
        try {
            return PaymentMethod.valueOf(method.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw AppException.badRequest("Phương thức thanh toán không được hỗ trợ: " + method);
        }
    }

    private void verifyOwnership(Payment payment, Long requesterUserId, boolean isAdmin) {
        if (!isAdmin && !payment.getUserId().equals(requesterUserId)) {
            throw AppException.forbidden("Bạn không có quyền truy cập giao dịch thanh toán này");
        }
    }

    private void publishPaymentCompleted(Payment payment) {
        PaymentCompletedEventPayload payload = new PaymentCompletedEventPayload(
                payment.getOrderId(),
                payment.getId()
        );
        rabbitTemplate.convertAndSend(
                ShopEvents.EXCHANGE,
                ShopEvents.PAYMENT_COMPLETED,
                EventEnvelope.of(ShopEvents.PAYMENT_COMPLETED, payload)
        );
    }

    private void publishPaymentFailed(Payment payment, String reason) {
        PaymentFailedEventPayload payload = new PaymentFailedEventPayload(
                payment.getOrderId(),
                payment.getId(),
                reason
        );
        rabbitTemplate.convertAndSend(
                ShopEvents.EXCHANGE,
                ShopEvents.PAYMENT_FAILED,
                EventEnvelope.of(ShopEvents.PAYMENT_FAILED, payload)
        );
    }
}
