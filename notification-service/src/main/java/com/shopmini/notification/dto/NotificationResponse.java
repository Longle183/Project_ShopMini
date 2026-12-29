package com.shopmini.notification.dto;

import com.shopmini.notification.entity.Notification;

import java.time.Instant;

public record NotificationResponse(
        Long id,
        String eventId,
        Long userId,
        String type,
        String title,
        String message,
        String referenceId,
        boolean isRead,
        Instant createdAt
) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getEventId(),
                notification.getUserId(),
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getReferenceId(),
                notification.isRead(),
                notification.getCreatedAt()
        );
    }
}
