package com.shopmini.notification.service;

import com.shopmini.common.event.EventEnvelope;
import com.shopmini.common.event.ShopEvents;
import com.shopmini.common.exception.AppException;
import com.shopmini.notification.dto.MarkAllReadResponse;
import com.shopmini.notification.dto.NotificationPageResponse;
import com.shopmini.notification.dto.NotificationResponse;
import com.shopmini.notification.entity.Notification;
import com.shopmini.notification.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final EmailDispatchService emailDispatchService;

    public NotificationService(
            NotificationRepository notificationRepository,
            EmailDispatchService emailDispatchService
    ) {
        this.notificationRepository = notificationRepository;
        this.emailDispatchService = emailDispatchService;
    }

    @Transactional
    public Optional<Notification> processEvent(EventEnvelope<Map<String, Object>> envelope) {
        if (envelope == null
                || envelope.eventId() == null || envelope.eventId().isBlank()
                || envelope.eventType() == null || envelope.eventType().isBlank()
                || envelope.payload() == null) {
            log.warn("Bỏ qua sự kiện thông báo không hợp lệ hoặc thiếu dữ liệu");
            return Optional.empty();
        }

        String eventId = envelope.eventId().trim();
        String eventType = envelope.eventType().trim();
        Map<String, Object> payload = envelope.payload();

        Long userId = extractLong(payload.get("userId"));
        if (userId == null) {
            log.debug("Bỏ qua sự kiện {} (eventId={}) vì payload không có userId", eventType, eventId);
            return Optional.empty();
        }

        if (notificationRepository.existsByEventIdAndUserId(eventId, userId)) {
            log.info("Bỏ qua sự kiện trùng lặp eventId={} cho userId={}", eventId, userId);
            return Optional.empty();
        }

        NotificationContent content = buildContent(eventType, userId, payload);
        if (content == null) {
            log.warn("Không hỗ trợ loại sự kiện {} (eventId={})", eventType, eventId);
            return Optional.empty();
        }

        Notification notification = new Notification();
        notification.setEventId(eventId);
        notification.setUserId(userId);
        notification.setType(eventType);
        notification.setTitle(content.title());
        notification.setMessage(content.message());
        notification.setReferenceId(content.referenceId());
        notification.setRead(false);

        Notification saved;
        try {
            saved = notificationRepository.save(notification);
        } catch (DataIntegrityViolationException ex) {
            log.info("Sự kiện trùng lặp eventId={} cho userId={} đã được xử lý trước đó", eventId, userId);
            return Optional.empty();
        }

        String recipient = content.email() != null && !content.email().isBlank()
                ? content.email()
                : "user#" + userId;
        emailDispatchService.dispatch(recipient, saved.getTitle(), saved.getMessage());

        return Optional.of(saved);
    }

    @Transactional(readOnly = true)
    public NotificationPageResponse getUserNotifications(Long userId, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<Notification> pageData = notificationRepository.findByUserIdOrderByCreatedAtDesc(
                userId, PageRequest.of(safePage, safeSize));
        long unreadCount = notificationRepository.countByUserIdAndIsReadFalse(userId);
        return NotificationPageResponse.from(pageData, unreadCount);
    }

    @Transactional
    public NotificationResponse markAsRead(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy thông báo"));
        if (!notification.getUserId().equals(userId)) {
            throw AppException.forbidden("Bạn không có quyền truy cập thông báo này");
        }
        if (!notification.isRead()) {
            notification.setRead(true);
            notification = notificationRepository.save(notification);
        }
        return NotificationResponse.from(notification);
    }

    @Transactional
    public MarkAllReadResponse markAllAsRead(Long userId) {
        int updated = notificationRepository.markAllAsReadByUserId(userId);
        return new MarkAllReadResponse(updated);
    }

    private NotificationContent buildContent(String eventType, Long userId, Map<String, Object> payload) {
        String email = extractString(payload.get("email"));

        return switch (eventType) {
            case ShopEvents.USER_REGISTERED -> {
                String fullName = extractString(payload.get("fullName"));
                String displayName = (fullName != null && !fullName.isBlank()) ? fullName : "bạn";
                yield new NotificationContent(
                        "Chào mừng đến với Shop Mini!",
                        "Xin chào " + displayName + ", tài khoản của bạn tại Shop Mini đã được đăng ký thành công. Chúc bạn mua sắm vui vẻ!",
                        String.valueOf(userId),
                        email
                );
            }
            case ShopEvents.ORDER_CREATED -> {
                String orderRef = resolveOrderReference(payload);
                BigDecimal finalAmount = extractBigDecimal(payload.get("finalAmount"));
                String amountText = finalAmount != null
                        ? " với tổng giá trị " + formatVnd(finalAmount)
                        : "";
                yield new NotificationContent(
                        "Đặt hàng thành công " + orderRef,
                        "Đơn hàng " + orderRef + amountText + " đã được tạo thành công và đang chờ xử lý.",
                        orderRef,
                        email
                );
            }
            case ShopEvents.ORDER_STATUS_CHANGED -> {
                String orderRef = resolveOrderReference(payload);
                String newStatus = extractString(payload.get("newStatus"));
                String statusLabel = translateOrderStatus(newStatus);
                yield new NotificationContent(
                        "Cập nhật trạng thái đơn hàng " + orderRef,
                        "Đơn hàng " + orderRef + " đã chuyển sang trạng thái: " + statusLabel + ".",
                        orderRef,
                        email
                );
            }
            case ShopEvents.ORDER_CANCELLED -> {
                String orderRef = resolveOrderReference(payload);
                yield new NotificationContent(
                        "Đơn hàng " + orderRef + " đã bị hủy",
                        "Đơn hàng " + orderRef + " của bạn đã được hủy. Nếu cần hỗ trợ, vui lòng liên hệ Shop Mini.",
                        orderRef,
                        email
                );
            }
            case ShopEvents.PAYMENT_COMPLETED -> {
                String orderRef = resolveOrderReference(payload);
                BigDecimal amount = extractBigDecimal(payload.get("amount"));
                String title = orderRef.isEmpty()
                        ? "Thanh toán thành công"
                        : "Thanh toán thành công đơn hàng " + orderRef;
                String amountPart = amount != null ? " " + formatVnd(amount) : "";
                String orderPart = orderRef.isEmpty() ? "" : " cho đơn hàng " + orderRef;
                yield new NotificationContent(
                        title,
                        "Thanh toán" + amountPart + orderPart + " đã hoàn tất. Cảm ơn bạn đã mua sắm tại Shop Mini!",
                        resolvePaymentReference(payload, orderRef),
                        email
                );
            }
            case ShopEvents.PAYMENT_FAILED -> {
                String orderRef = resolveOrderReference(payload);
                String reason = extractString(payload.get("reason"));
                String title = orderRef.isEmpty()
                        ? "Thanh toán thất bại"
                        : "Thanh toán thất bại đơn hàng " + orderRef;
                String orderPart = orderRef.isEmpty() ? "" : " cho đơn hàng " + orderRef;
                String reasonPart = (reason != null && !reason.isBlank())
                        ? " Lý do: " + reason + "."
                        : " Vui lòng kiểm tra và thử lại.";
                yield new NotificationContent(
                        title,
                        "Thanh toán" + orderPart + " không thành công." + reasonPart,
                        resolvePaymentReference(payload, orderRef),
                        email
                );
            }
            default -> null;
        };
    }

    private String resolveOrderReference(Map<String, Object> payload) {
        String orderCode = extractString(payload.get("orderCode"));
        if (orderCode != null && !orderCode.isBlank()) {
            return orderCode;
        }
        Long orderId = extractLong(payload.get("orderId"));
        return orderId != null ? "#" + orderId : "";
    }

    private String resolvePaymentReference(Map<String, Object> payload, String orderRef) {
        if (!orderRef.isEmpty()) {
            return orderRef;
        }
        Long paymentId = extractLong(payload.get("paymentId"));
        return paymentId != null ? "PAY-" + paymentId : null;
    }

    private String translateOrderStatus(String status) {
        if (status == null || status.isBlank()) {
            return "Đang cập nhật";
        }
        return switch (status.trim().toUpperCase(Locale.ROOT)) {
            case "PENDING_PAYMENT" -> "Chờ thanh toán";
            case "PENDING" -> "Chờ xác nhận";
            case "CONFIRMED" -> "Đã xác nhận";
            case "PROCESSING" -> "Đang chuẩn bị hàng";
            case "SHIPPED", "SHIPPING" -> "Đang giao hàng";
            case "DELIVERED" -> "Đã giao hàng";
            case "CANCELLED" -> "Đã hủy";
            default -> status;
        };
    }

    static String formatVnd(BigDecimal amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.of("vi", "VN"));
        symbols.setGroupingSeparator('.');
        DecimalFormat formatter = new DecimalFormat("#,##0", symbols);
        return formatter.format(amount.setScale(0, RoundingMode.HALF_UP)) + " VNĐ";
    }

    private Long extractLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String str && !str.isBlank()) {
            try {
                return Long.parseLong(str.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private BigDecimal extractBigDecimal(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal bd) {
            return bd;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        if (value instanceof String str && !str.isBlank()) {
            try {
                return new BigDecimal(str.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private String extractString(Object value) {
        if (value == null) {
            return null;
        }
        String str = String.valueOf(value).trim();
        return str.isEmpty() ? null : str;
    }

    private record NotificationContent(
            String title,
            String message,
            String referenceId,
            String email
    ) {
    }
}
