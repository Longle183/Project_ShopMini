package com.shopmini.notification.dto;

import com.shopmini.notification.entity.ChatMessage;

import java.time.Instant;

public record ChatMessageResponse(
        Long id,
        Long customerId,
        String customerName,
        String customerEmail,
        String senderRole,
        String senderName,
        String content,
        boolean read,
        Instant createdAt
) {
    public static ChatMessageResponse from(ChatMessage msg) {
        return new ChatMessageResponse(
                msg.getId(),
                msg.getCustomerId(),
                msg.getCustomerName(),
                msg.getCustomerEmail(),
                msg.getSenderRole(),
                msg.getSenderName(),
                msg.getContent(),
                msg.isRead(),
                msg.getCreatedAt()
        );
    }
}
