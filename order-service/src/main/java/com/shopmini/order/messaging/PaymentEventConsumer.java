package com.shopmini.order.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopmini.common.event.EventEnvelope;
import com.shopmini.common.event.ShopEvents;
import com.shopmini.order.config.RabbitConfig;
import com.shopmini.order.dto.PaymentCompletedEventPayload;
import com.shopmini.order.dto.PaymentFailedEventPayload;
import com.shopmini.order.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class PaymentEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventConsumer.class);

    private final OrderService orderService;
    private final ObjectMapper objectMapper;

    public PaymentEventConsumer(OrderService orderService, ObjectMapper objectMapper) {
        this.orderService = orderService;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = RabbitConfig.PAYMENT_EVENTS_QUEUE)
    public void onPaymentEvent(EventEnvelope<Map<String, Object>> envelope) {
        if (envelope == null || envelope.eventType() == null || envelope.payload() == null) {
            log.warn("Received empty payment event envelope");
            return;
        }

        String eventType = envelope.eventType();
        log.info("Processing payment event {} type={}", envelope.eventId(), eventType);

        if (ShopEvents.PAYMENT_COMPLETED.equals(eventType)) {
            PaymentCompletedEventPayload payload = objectMapper.convertValue(
                    envelope.payload(), PaymentCompletedEventPayload.class);
            orderService.handlePaymentCompleted(payload);
        } else if (ShopEvents.PAYMENT_FAILED.equals(eventType)) {
            PaymentFailedEventPayload payload = objectMapper.convertValue(
                    envelope.payload(), PaymentFailedEventPayload.class);
            orderService.handlePaymentFailed(payload);
        } else {
            log.warn("Ignoring unexpected eventType={} on payment events queue", eventType);
        }
    }
}
