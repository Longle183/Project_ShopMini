package com.shopmini.catalog.messaging;

import com.shopmini.catalog.config.RabbitConfig;
import com.shopmini.catalog.dto.OrderCancelledEventPayload;
import com.shopmini.catalog.service.InventoryService;
import com.shopmini.common.event.EventEnvelope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class OrderCancelledConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderCancelledConsumer.class);

    private final InventoryService inventoryService;

    public OrderCancelledConsumer(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @RabbitListener(queues = RabbitConfig.ORDER_CANCELLED_QUEUE)
    public void onOrderCancelled(EventEnvelope<OrderCancelledEventPayload> envelope) {
        if (envelope == null || envelope.payload() == null) {
            log.warn("Received empty order.cancelled event");
            return;
        }
        OrderCancelledEventPayload payload = envelope.payload();
        log.info("Processing order.cancelled event {} for orderId={} mode={}",
                envelope.eventId(), payload.orderId(), payload.inventoryMode());
        inventoryService.handleOrderCancelled(payload);
    }
}
