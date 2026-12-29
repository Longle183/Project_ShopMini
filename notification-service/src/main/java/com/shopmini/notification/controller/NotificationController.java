package com.shopmini.notification.controller;

import com.shopmini.common.dto.ApiResponse;
import com.shopmini.common.exception.AppException;
import com.shopmini.common.security.UserContextHeaders;
import com.shopmini.notification.dto.MarkAllReadResponse;
import com.shopmini.notification.dto.NotificationPageResponse;
import com.shopmini.notification.dto.NotificationResponse;
import com.shopmini.notification.service.NotificationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ApiResponse<NotificationPageResponse> getNotifications(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Long userId = resolveUserId(userIdHeader);
        return ApiResponse.ok(notificationService.getUserNotifications(userId, page, size));
    }

    @PatchMapping("/{id}/read")
    public ApiResponse<NotificationResponse> markAsRead(
            @PathVariable Long id,
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader
    ) {
        Long userId = resolveUserId(userIdHeader);
        return ApiResponse.ok(
                notificationService.markAsRead(id, userId),
                "Đã đánh dấu thông báo là đã đọc"
        );
    }

    @PatchMapping("/read-all")
    public ApiResponse<MarkAllReadResponse> markAllAsRead(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader
    ) {
        Long userId = resolveUserId(userIdHeader);
        return ApiResponse.ok(
                notificationService.markAllAsRead(userId),
                "Đã đánh dấu tất cả thông báo là đã đọc"
        );
    }

    private Long resolveUserId(String userIdHeader) {
        if (userIdHeader == null || userIdHeader.isBlank()) {
            throw AppException.unauthorized("Thiếu thông tin người dùng (X-User-Id)");
        }
        try {
            return Long.parseLong(userIdHeader.trim());
        } catch (NumberFormatException ex) {
            throw AppException.badRequest("Header X-User-Id không hợp lệ");
        }
    }
}
