package com.shopmini.notification.dto;

import java.time.Instant;

public record ChatConversationSummary(
        Long customerId,
        String customerName,
        String customerEmail,
        String lastMessage,
        String lastSenderRole,
        Instant lastMessageAt,
        long unreadCount
) {
}
