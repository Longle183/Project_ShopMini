package com.shopmini.notification.messaging;

import com.shopmini.common.event.EventEnvelope;
import com.shopmini.notification.config.RabbitConfig;
import com.shopmini.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ShopEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(ShopEventConsumer.class);

    private final NotificationService notificationService;

    public ShopEventConsumer(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @RabbitListener(queues = RabbitConfig.SHOP_EVENTS_QUEUE)
    public void onShopEvent(EventEnvelope<Map<String, Object>> envelope) {
        if (envelope == null || envelope.eventType() == null || envelope.payload() == null) {
            log.warn("Nhận được sự kiện rỗng trên hàng đợi thông báo");
            return;
        }
        log.info("Đang xử lý sự kiện {} type={}", envelope.eventId(), envelope.eventType());
        notificationService.processEvent(envelope);
    }
}
