package com.shopmini.payment.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopmini.common.event.ShopEvents;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String ORDER_EVENTS_QUEUE = "payment.order.events.queue";

    @Bean
    public TopicExchange shopEventsExchange() {
        return new TopicExchange(ShopEvents.EXCHANGE, true, false);
    }

    @Bean
    public Queue orderEventsQueue() {
        return new Queue(ORDER_EVENTS_QUEUE, true);
    }

    @Bean
    public Binding orderStatusChangedBinding(Queue orderEventsQueue, TopicExchange shopEventsExchange) {
        return BindingBuilder.bind(orderEventsQueue)
                .to(shopEventsExchange)
                .with(ShopEvents.ORDER_STATUS_CHANGED);
    }

    @Bean
    public Binding orderCancelledBinding(Queue orderEventsQueue, TopicExchange shopEventsExchange) {
        return BindingBuilder.bind(orderEventsQueue)
                .to(shopEventsExchange)
                .with(ShopEvents.ORDER_CANCELLED);
    }

    @Bean
    public MessageConverter jacksonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
