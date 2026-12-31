package com.shopmini.notification.controller;

import com.shopmini.common.dto.ApiResponse;
import com.shopmini.common.exception.AppException;
import com.shopmini.common.security.UserContextHeaders;
import com.shopmini.notification.dto.ChatConversationSummary;
import com.shopmini.notification.dto.ChatMessageResponse;
import com.shopmini.notification.dto.SendChatMessageRequest;
import com.shopmini.notification.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/messages")
    public ApiResponse<List<ChatMessageResponse>> getMyMessages(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader
    ) {
        Long userId = parseUserId(userIdHeader);
        return ApiResponse.ok(chatService.getCustomerMessages(userId));
    }

    @PostMapping("/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ChatMessageResponse> sendMyMessage(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader,
            @RequestHeader(value = UserContextHeaders.USER_EMAIL, required = false) String userEmail,
            @Valid @RequestBody SendChatMessageRequest request
    ) {
        Long userId = parseUserId(userIdHeader);
        return ApiResponse.ok(
                chatService.sendCustomerMessage(userId, userEmail, request),
                "Đã gửi tin nhắn tới QTV"
        );
    }

    @GetMapping("/unread-count")
    public ApiResponse<Map<String, Long>> getUnreadCount(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader,
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String rolesHeader
    ) {
        Long userId = parseUserId(userIdHeader);
        long count = chatService.getUnreadCount(userId, isAdmin(rolesHeader));
        return ApiResponse.ok(Map.of("unreadCount", count));
    }

    @GetMapping("/admin/conversations")
    public ApiResponse<List<ChatConversationSummary>> getAdminConversations(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String rolesHeader
    ) {
        requireAdmin(rolesHeader);
        return ApiResponse.ok(chatService.listConversationsForAdmin());
    }

    @GetMapping("/admin/conversations/{customerId}")
    public ApiResponse<List<ChatMessageResponse>> getAdminConversationMessages(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String rolesHeader,
            @PathVariable Long customerId
    ) {
        requireAdmin(rolesHeader);
        return ApiResponse.ok(chatService.getConversationForAdmin(customerId));
    }

    @PostMapping("/admin/conversations/{customerId}/reply")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ChatMessageResponse> sendAdminReply(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String rolesHeader,
            @PathVariable Long customerId,
            @Valid @RequestBody SendChatMessageRequest request
    ) {
        requireAdmin(rolesHeader);
        return ApiResponse.ok(
                chatService.sendAdminReply(customerId, request),
                "Đã gửi phản hồi cho khách hàng"
        );
    }

    private Long parseUserId(String userIdHeader) {
        if (userIdHeader == null || userIdHeader.isBlank()) {
            throw AppException.unauthorized("Vui lòng đăng nhập để sử dụng trò chuyện");
        }
        try {
            return Long.parseLong(userIdHeader.trim());
        } catch (NumberFormatException ex) {
            throw AppException.unauthorized("Thông tin người dùng không hợp lệ");
        }
    }

    private boolean isAdmin(String rolesHeader) {
        return rolesHeader != null && Arrays.stream(rolesHeader.split(","))
                .map(String::trim)
                .anyMatch(r -> r.equalsIgnoreCase("ADMIN") || r.equalsIgnoreCase("ROLE_ADMIN"));
    }

    private void requireAdmin(String rolesHeader) {
        if (!isAdmin(rolesHeader)) {
            throw AppException.forbidden("Bạn không có quyền quản trị để xem hộp thư khách hàng");
        }
    }
}
