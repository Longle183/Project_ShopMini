package com.shopmini.notification.repository;

import com.shopmini.notification.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findByCustomerIdOrderByCreatedAtAsc(Long customerId);

    List<ChatMessage> findAllByOrderByCreatedAtDesc();

    long countByCustomerIdAndSenderRoleAndReadFalse(Long customerId, String senderRole);

    long countBySenderRoleAndReadFalse(String senderRole);

    @Modifying
    @Query("UPDATE ChatMessage m SET m.read = true WHERE m.customerId = :customerId AND m.senderRole = :senderRole AND m.read = false")
    int markReadByCustomerAndSenderRole(@Param("customerId") Long customerId, @Param("senderRole") String senderRole);
}
