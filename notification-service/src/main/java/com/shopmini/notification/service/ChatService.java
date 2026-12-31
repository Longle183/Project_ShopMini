package com.shopmini.notification.service;

import com.shopmini.notification.dto.ChatConversationSummary;
import com.shopmini.notification.dto.ChatMessageResponse;
import com.shopmini.notification.dto.SendChatMessageRequest;
import com.shopmini.notification.entity.ChatMessage;
import com.shopmini.notification.repository.ChatMessageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ChatService {

    public static final String ROLE_CUSTOMER = "CUSTOMER";
    public static final String ROLE_ADMIN = "ADMIN";

    private final ChatMessageRepository chatRepository;

    public ChatService(ChatMessageRepository chatRepository) {
        this.chatRepository = chatRepository;
    }

    @Transactional
    public List<ChatMessageResponse> getCustomerMessages(Long customerId) {
        chatRepository.markReadByCustomerAndSenderRole(customerId, ROLE_ADMIN);
        return chatRepository.findByCustomerIdOrderByCreatedAtAsc(customerId).stream()
                .map(ChatMessageResponse::from)
                .toList();
    }

    @Transactional
    public ChatMessageResponse sendCustomerMessage(
            Long customerId,
            String customerEmail,
            SendChatMessageRequest request
    ) {
        String displayName = resolveCustomerName(request.senderName(), customerEmail);
        ChatMessage msg = new ChatMessage();
        msg.setCustomerId(customerId);
        msg.setCustomerName(displayName);
        msg.setCustomerEmail(customerEmail);
        msg.setSenderRole(ROLE_CUSTOMER);
        msg.setSenderName(displayName);
        msg.setContent(request.content().trim());
        msg.setRead(false);
        return ChatMessageResponse.from(chatRepository.save(msg));
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId, boolean isAdmin) {
        if (isAdmin) {
            return chatRepository.countBySenderRoleAndReadFalse(ROLE_CUSTOMER);
        }
        return chatRepository.countByCustomerIdAndSenderRoleAndReadFalse(userId, ROLE_ADMIN);
    }

    @Transactional(readOnly = true)
    public List<ChatConversationSummary> listConversationsForAdmin() {
        List<ChatMessage> allDesc = chatRepository.findAllByOrderByCreatedAtDesc();
        Map<Long, ChatMessage> latestByCustomer = new LinkedHashMap<>();
        Map<Long, Long> unreadByCustomer = new LinkedHashMap<>();

        for (ChatMessage m : allDesc) {
            latestByCustomer.putIfAbsent(m.getCustomerId(), m);
            if (ROLE_CUSTOMER.equals(m.getSenderRole()) && !m.isRead()) {
                unreadByCustomer.merge(m.getCustomerId(), 1L, Long::sum);
            }
        }

        List<ChatConversationSummary> summaries = new ArrayList<>();
        for (Map.Entry<Long, ChatMessage> entry : latestByCustomer.entrySet()) {
            ChatMessage latest = entry.getValue();
            summaries.add(new ChatConversationSummary(
                    latest.getCustomerId(),
                    latest.getCustomerName(),
                    latest.getCustomerEmail(),
                    latest.getContent(),
                    latest.getSenderRole(),
                    latest.getCreatedAt(),
                    unreadByCustomer.getOrDefault(latest.getCustomerId(), 0L)
            ));
        }
        return summaries;
    }

    @Transactional
    public List<ChatMessageResponse> getConversationForAdmin(Long customerId) {
        chatRepository.markReadByCustomerAndSenderRole(customerId, ROLE_CUSTOMER);
        return chatRepository.findByCustomerIdOrderByCreatedAtAsc(customerId).stream()
                .map(ChatMessageResponse::from)
                .toList();
    }

    @Transactional
    public ChatMessageResponse sendAdminReply(Long customerId, SendChatMessageRequest request) {
        List<ChatMessage> existing = chatRepository.findByCustomerIdOrderByCreatedAtAsc(customerId);
        String customerName = existing.isEmpty() ? ("Khách hàng #" + customerId) : existing.get(0).getCustomerName();
        String customerEmail = existing.isEmpty() ? null : existing.get(0).getCustomerEmail();
        String adminName = (request.senderName() != null && !request.senderName().isBlank())
                ? request.senderName().trim()
                : "Quản trị viên Shop Mini";

        chatRepository.markReadByCustomerAndSenderRole(customerId, ROLE_CUSTOMER);

        ChatMessage reply = new ChatMessage();
        reply.setCustomerId(customerId);
        reply.setCustomerName(customerName);
        reply.setCustomerEmail(customerEmail);
        reply.setSenderRole(ROLE_ADMIN);
        reply.setSenderName(adminName);
        reply.setContent(request.content().trim());
        reply.setRead(false);
        return ChatMessageResponse.from(chatRepository.save(reply));
    }

    private String resolveCustomerName(String providedName, String email) {
        if (providedName != null && !providedName.isBlank()) {
            return providedName.trim();
        }
        if (email != null && email.contains("@")) {
            return email.substring(0, email.indexOf('@'));
        }
        return "Khách hàng Shop Mini";
    }
}
