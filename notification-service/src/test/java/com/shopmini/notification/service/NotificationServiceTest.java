package com.shopmini.notification.service;

import com.shopmini.common.event.EventEnvelope;
import com.shopmini.common.event.ShopEvents;
import com.shopmini.common.exception.AppException;
import com.shopmini.notification.dto.MarkAllReadResponse;
import com.shopmini.notification.dto.NotificationPageResponse;
import com.shopmini.notification.dto.NotificationResponse;
import com.shopmini.notification.entity.Notification;
import com.shopmini.notification.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private EmailDispatchService emailDispatchService;

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService(notificationRepository, emailDispatchService);
    }

    @Test
    void processEvent_userRegistered_persistsVietnameseNotificationOnce() {
        EventEnvelope<Map<String, Object>> envelope = new EventEnvelope<>(
                "evt-user-1",
                ShopEvents.USER_REGISTERED,
                Instant.now(),
                Map.of("userId", 10L, "email", "an@shopmini.vn", "fullName", "Nguyễn Văn An")
        );

        when(notificationRepository.existsByEventIdAndUserId("evt-user-1", 10L)).thenReturn(false);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<Notification> result = notificationService.processEvent(envelope);

        assertThat(result).isPresent();
        Notification saved = result.get();
        assertThat(saved.getEventId()).isEqualTo("evt-user-1");
        assertThat(saved.getUserId()).isEqualTo(10L);
        assertThat(saved.getTitle()).contains("Chào mừng");
        assertThat(saved.getMessage()).contains("Nguyễn Văn An");
        assertThat(saved.isRead()).isFalse();

        verify(notificationRepository).save(any(Notification.class));
        verify(emailDispatchService).dispatch(eq("an@shopmini.vn"), eq(saved.getTitle()), eq(saved.getMessage()));
    }

    @Test
    void processEvent_orderCreated_persistsVietnameseNotificationWithVndAmount() {
        EventEnvelope<Map<String, Object>> envelope = new EventEnvelope<>(
                "evt-order-1",
                ShopEvents.ORDER_CREATED,
                Instant.now(),
                Map.of(
                        "orderId", 101L,
                        "orderCode", "SM-2026-0001",
                        "userId", 10L,
                        "finalAmount", new BigDecimal("1500000"),
                        "paymentMethod", "COD",
                        "status", "PENDING"
                )
        );

        when(notificationRepository.existsByEventIdAndUserId("evt-order-1", 10L)).thenReturn(false);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<Notification> result = notificationService.processEvent(envelope);

        assertThat(result).isPresent();
        Notification saved = result.get();
        assertThat(saved.getTitle()).contains("SM-2026-0001");
        assertThat(saved.getMessage()).contains("SM-2026-0001").contains("1.500.000 VNĐ");
        assertThat(saved.getReferenceId()).isEqualTo("SM-2026-0001");
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void processEvent_orderStatusChanged_persistsVietnameseStatusNotification() {
        EventEnvelope<Map<String, Object>> envelope = new EventEnvelope<>(
                "evt-status-1",
                ShopEvents.ORDER_STATUS_CHANGED,
                Instant.now(),
                Map.of(
                        "orderId", 101L,
                        "orderCode", "SM-2026-0001",
                        "userId", 10L,
                        "oldStatus", "CONFIRMED",
                        "newStatus", "SHIPPED",
                        "paymentMethod", "COD"
                )
        );

        when(notificationRepository.existsByEventIdAndUserId("evt-status-1", 10L)).thenReturn(false);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<Notification> result = notificationService.processEvent(envelope);

        assertThat(result).isPresent();
        Notification saved = result.get();
        assertThat(saved.getTitle()).contains("SM-2026-0001");
        assertThat(saved.getMessage()).contains("Đang giao hàng");
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void processEvent_orderCancelled_persistsVietnameseCancellationNotification() {
        EventEnvelope<Map<String, Object>> envelope = new EventEnvelope<>(
                "evt-cancel-1",
                ShopEvents.ORDER_CANCELLED,
                Instant.now(),
                Map.of(
                        "orderId", 101L,
                        "userId", 10L,
                        "orderCode", "SM-2026-0001",
                        "inventoryMode", "RELEASE",
                        "paymentMethod", "COD"
                )
        );

        when(notificationRepository.existsByEventIdAndUserId("evt-cancel-1", 10L)).thenReturn(false);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<Notification> result = notificationService.processEvent(envelope);

        assertThat(result).isPresent();
        Notification saved = result.get();
        assertThat(saved.getTitle()).contains("hủy").contains("SM-2026-0001");
        assertThat(saved.getMessage()).contains("SM-2026-0001");
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void processEvent_paymentCompleted_persistsVietnameseNotification() {
        EventEnvelope<Map<String, Object>> envelope = new EventEnvelope<>(
                "evt-pay-ok-1",
                ShopEvents.PAYMENT_COMPLETED,
                Instant.now(),
                Map.of(
                        "userId", 10L,
                        "orderId", 101L,
                        "orderCode", "SM-2026-0001",
                        "paymentId", 501L,
                        "amount", new BigDecimal("750000")
                )
        );

        when(notificationRepository.existsByEventIdAndUserId("evt-pay-ok-1", 10L)).thenReturn(false);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<Notification> result = notificationService.processEvent(envelope);

        assertThat(result).isPresent();
        Notification saved = result.get();
        assertThat(saved.getTitle()).contains("Thanh toán thành công");
        assertThat(saved.getMessage()).contains("750.000 VNĐ").contains("SM-2026-0001");
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void processEvent_paymentFailed_persistsVietnameseNotificationWithReason() {
        EventEnvelope<Map<String, Object>> envelope = new EventEnvelope<>(
                "evt-pay-fail-1",
                ShopEvents.PAYMENT_FAILED,
                Instant.now(),
                Map.of(
                        "userId", 10L,
                        "orderId", 101L,
                        "paymentId", 502L,
                        "reason", "Số dư không đủ"
                )
        );

        when(notificationRepository.existsByEventIdAndUserId("evt-pay-fail-1", 10L)).thenReturn(false);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<Notification> result = notificationService.processEvent(envelope);

        assertThat(result).isPresent();
        Notification saved = result.get();
        assertThat(saved.getTitle()).contains("Thanh toán thất bại");
        assertThat(saved.getMessage()).contains("Số dư không đủ").contains("#101");
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    void processEvent_paymentWithoutUserId_skipsGracefully() {
        EventEnvelope<Map<String, Object>> envelope = new EventEnvelope<>(
                "evt-pay-nouser-1",
                ShopEvents.PAYMENT_COMPLETED,
                Instant.now(),
                Map.of("orderId", 101L, "paymentId", 501L)
        );

        Optional<Notification> result = notificationService.processEvent(envelope);

        assertThat(result).isEmpty();
        verify(notificationRepository, never()).save(any());
        verify(emailDispatchService, never()).dispatch(any(), any(), any());
    }

    @Test
    void processEvent_duplicateEventIdForSameUser_isIgnoredIdempotently() {
        EventEnvelope<Map<String, Object>> envelope = new EventEnvelope<>(
                "evt-dup-1",
                ShopEvents.ORDER_CREATED,
                Instant.now(),
                Map.of("orderId", 101L, "orderCode", "SM-2026-0001", "userId", 10L, "finalAmount", 500000)
        );

        when(notificationRepository.existsByEventIdAndUserId("evt-dup-1", 10L)).thenReturn(true);

        Optional<Notification> result = notificationService.processEvent(envelope);

        assertThat(result).isEmpty();
        verify(notificationRepository, never()).save(any());
        verify(emailDispatchService, never()).dispatch(any(), any(), any());
    }

    @Test
    void markAsRead_nonOwner_throwsForbidden() {
        Notification notification = new Notification();
        notification.setId(5L);
        notification.setUserId(10L);
        notification.setRead(false);

        when(notificationRepository.findById(5L)).thenReturn(Optional.of(notification));

        assertThatThrownBy(() -> notificationService.markAsRead(5L, 99L))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));

        verify(notificationRepository, never()).save(any());
    }

    @Test
    void markAsRead_owner_marksNotificationAsRead() {
        Notification notification = new Notification();
        notification.setId(5L);
        notification.setEventId("evt-1");
        notification.setUserId(10L);
        notification.setType(ShopEvents.ORDER_CREATED);
        notification.setTitle("Đặt hàng thành công");
        notification.setMessage("Đơn hàng đã được tạo");
        notification.setRead(false);

        when(notificationRepository.findById(5L)).thenReturn(Optional.of(notification));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        NotificationResponse response = notificationService.markAsRead(5L, 10L);

        assertThat(response.isRead()).isTrue();
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertThat(captor.getValue().isRead()).isTrue();
    }

    @Test
    void markAllAsRead_updatesUnreadNotificationsForUser() {
        when(notificationRepository.markAllAsReadByUserId(10L)).thenReturn(3);

        MarkAllReadResponse response = notificationService.markAllAsRead(10L);

        assertThat(response.updatedCount()).isEqualTo(3);
        verify(notificationRepository).markAllAsReadByUserId(10L);
    }

    @Test
    void getUserNotifications_returnsPagedNotificationsWithUnreadCount() {
        Notification notification = new Notification();
        notification.setId(1L);
        notification.setEventId("evt-1");
        notification.setUserId(10L);
        notification.setType(ShopEvents.ORDER_CREATED);
        notification.setTitle("Đặt hàng thành công");
        notification.setMessage("Nội dung");
        notification.setRead(false);
        notification.setCreatedAt(Instant.now());

        Page<Notification> page = new PageImpl<>(List.of(notification));
        when(notificationRepository.findByUserIdOrderByCreatedAtDesc(eq(10L), any(Pageable.class))).thenReturn(page);
        when(notificationRepository.countByUserIdAndIsReadFalse(10L)).thenReturn(4L);

        NotificationPageResponse response = notificationService.getUserNotifications(10L, 0, 20);

        assertThat(response.content()).hasSize(1);
        assertThat(response.unreadCount()).isEqualTo(4L);
    }
}
