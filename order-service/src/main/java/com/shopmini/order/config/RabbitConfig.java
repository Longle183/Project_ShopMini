package com.shopmini.order.config;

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

    public static final String PAYMENT_EVENTS_QUEUE = "order.payment.events.queue";

    @Bean
    public TopicExchange shopEventsExchange() {
        return new TopicExchange(ShopEvents.EXCHANGE, true, false);
    }

    @Bean
    public Queue paymentEventsQueue() {
        return new Queue(PAYMENT_EVENTS_QUEUE, true);
    }

    @Bean
    public Binding paymentCompletedBinding(Queue paymentEventsQueue, TopicExchange shopEventsExchange) {
        return BindingBuilder.bind(paymentEventsQueue)
                .to(shopEventsExchange)
                .with(ShopEvents.PAYMENT_COMPLETED);
    }

    @Bean
    public Binding paymentFailedBinding(Queue paymentEventsQueue, TopicExchange shopEventsExchange) {
        return BindingBuilder.bind(paymentEventsQueue)
                .to(shopEventsExchange)
                .with(ShopEvents.PAYMENT_FAILED);
    }

    @Bean
    public MessageConverter jacksonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
