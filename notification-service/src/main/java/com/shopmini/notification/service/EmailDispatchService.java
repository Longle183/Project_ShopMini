package com.shopmini.notification.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailDispatchService {

    private static final Logger log = LoggerFactory.getLogger(EmailDispatchService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final boolean mailEnabled;
    private final String fromAddress;

    public EmailDispatchService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${app.mail.enabled:false}") boolean mailEnabled,
            @Value("${app.mail.from:no-reply@shopmini.vn}") String fromAddress
    ) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailEnabled = mailEnabled;
        this.fromAddress = fromAddress;
    }

    public void dispatch(String recipient, String subject, String body) {
        if (recipient == null || recipient.isBlank()) {
            log.debug("Bỏ qua gửi email vì không có thông tin người nhận cho tiêu đề: {}", subject);
            return;
        }

        JavaMailSender mailSender = mailSenderProvider != null ? mailSenderProvider.getIfAvailable() : null;
        if (!mailEnabled || mailSender == null || !recipient.contains("@")) {
            log.info("[EMAIL PREVIEW] Gửi tới: {} | Tiêu đề: {} | Nội dung: {}", recipient, subject, body);
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(recipient);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
            log.info("Đã gửi email thông báo tới {} với tiêu đề: {}", recipient, subject);
        } catch (Exception ex) {
            log.error("Không thể gửi email tới {} (tiêu đề: {}): {}", recipient, subject, ex.getMessage());
        }
    }
}
