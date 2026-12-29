package com.shopmini.notification.dto;

import com.shopmini.notification.entity.Notification;
import org.springframework.data.domain.Page;

import java.util.List;

public record NotificationPageResponse(
        List<NotificationResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        long unreadCount
) {

    public static NotificationPageResponse from(Page<Notification> pageData, long unreadCount) {
        return new NotificationPageResponse(
                pageData.getContent().stream().map(NotificationResponse::from).toList(),
                pageData.getNumber(),
                pageData.getSize(),
                pageData.getTotalElements(),
                pageData.getTotalPages(),
                unreadCount
        );
    }
}
