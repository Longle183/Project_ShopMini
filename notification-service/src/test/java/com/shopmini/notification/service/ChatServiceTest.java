package com.shopmini.notification.service;

import com.shopmini.notification.dto.ChatConversationSummary;
import com.shopmini.notification.dto.ChatMessageResponse;
import com.shopmini.notification.dto.SendChatMessageRequest;
import com.shopmini.notification.entity.ChatMessage;
import com.shopmini.notification.repository.ChatMessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private ChatMessageRepository chatRepository;

    private ChatService chatService;

    @BeforeEach
    void setUp() {
        chatService = new ChatService(chatRepository);
    }

    @Test
    void sendCustomerMessage_savesWithCustomerRole() {
        when(chatRepository.save(any(ChatMessage.class))).thenAnswer(inv -> {
            ChatMessage m = inv.getArgument(0);
            m.setId(1L);
            m.setCreatedAt(Instant.now());
            return m;
        });

        ChatMessageResponse res = chatService.sendCustomerMessage(
                2L,
                "customer@shopmini.local",
                new SendChatMessageRequest("Shop ơi còn iPhone 17 không ạ?", "Nguyễn Văn Khách")
        );

        assertThat(res.id()).isEqualTo(1L);
        assertThat(res.senderRole()).isEqualTo(ChatService.ROLE_CUSTOMER);
        assertThat(res.customerName()).isEqualTo("Nguyễn Văn Khách");
    }

    @Test
    void listConversationsForAdmin_groupsByCustomerAndCountsUnread() {
        ChatMessage m1 = new ChatMessage();
        m1.setId(2L);
        m1.setCustomerId(2L);
        m1.setCustomerName("Nguyễn Văn Khách");
        m1.setCustomerEmail("customer@shopmini.local");
        m1.setSenderRole(ChatService.ROLE_CUSTOMER);
        m1.setSenderName("Nguyễn Văn Khách");
        m1.setContent("Cho mình hỏi bảo hành");
        m1.setRead(false);
        m1.setCreatedAt(Instant.now());

        when(chatRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(m1));

        List<ChatConversationSummary> list = chatService.listConversationsForAdmin();
        assertThat(list).hasSize(1);
        assertThat(list.get(0).customerId()).isEqualTo(2L);
        assertThat(list.get(0).unreadCount()).isEqualTo(1L);
    }

    @Test
    void sendAdminReply_marksCustomerMessagesReadAndSavesAdminReply() {
        ChatMessage existing = new ChatMessage();
        existing.setCustomerId(2L);
        existing.setCustomerName("Nguyễn Văn Khách");
        existing.setCustomerEmail("customer@shopmini.local");

        when(chatRepository.findByCustomerIdOrderByCreatedAtAsc(2L)).thenReturn(List.of(existing));
        when(chatRepository.save(any(ChatMessage.class))).thenAnswer(inv -> {
            ChatMessage m = inv.getArgument(0);
            m.setId(5L);
            m.setCreatedAt(Instant.now());
            return m;
        });

        ChatMessageResponse reply = chatService.sendAdminReply(
                2L,
                new SendChatMessageRequest("Dạ còn hàng sẵn giao 2 giờ ạ!", "QTV Shop Mini")
        );

        verify(chatRepository).markReadByCustomerAndSenderRole(2L, ChatService.ROLE_CUSTOMER);
        assertThat(reply.senderRole()).isEqualTo(ChatService.ROLE_ADMIN);
        assertThat(reply.content()).isEqualTo("Dạ còn hàng sẵn giao 2 giờ ạ!");
    }
}
