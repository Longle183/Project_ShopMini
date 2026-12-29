package com.shopmini.payment.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopmini.common.event.EventEnvelope;
import com.shopmini.common.event.ShopEvents;
import com.shopmini.payment.config.RabbitConfig;
import com.shopmini.payment.dto.OrderCancelledEventPayload;
import com.shopmini.payment.dto.OrderStatusChangedEventPayload;
import com.shopmini.payment.service.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class OrderEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);

    private final PaymentService paymentService;
    private final ObjectMapper objectMapper;

    public OrderEventConsumer(PaymentService paymentService, ObjectMapper objectMapper) {
        this.paymentService = paymentService;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = RabbitConfig.ORDER_EVENTS_QUEUE)
    public void onOrderEvent(EventEnvelope<Map<String, Object>> envelope) {
        if (envelope == null || envelope.eventType() == null || envelope.payload() == null) {
            log.warn("Received empty order event envelope");
            return;
        }

        String eventType = envelope.eventType();
        log.info("Processing order event {} type={}", envelope.eventId(), eventType);

        if (ShopEvents.ORDER_STATUS_CHANGED.equals(eventType)) {
            OrderStatusChangedEventPayload payload = objectMapper.convertValue(
                    envelope.payload(), OrderStatusChangedEventPayload.class);
            paymentService.handleOrderStatusChanged(payload);
        } else if (ShopEvents.ORDER_CANCELLED.equals(eventType)) {
            OrderCancelledEventPayload payload = objectMapper.convertValue(
                    envelope.payload(), OrderCancelledEventPayload.class);
            paymentService.handleOrderCancelled(payload);
        } else {
            log.warn("Ignoring unexpected eventType={} on payment order events queue", eventType);
        }
    }
}
