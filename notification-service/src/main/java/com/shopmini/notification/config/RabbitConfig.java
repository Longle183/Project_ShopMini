package com.shopmini.notification.config;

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

    public static final String SHOP_EVENTS_QUEUE = "notification.shop.events.queue";

    @Bean
    public TopicExchange shopEventsExchange() {
        return new TopicExchange(ShopEvents.EXCHANGE, true, false);
    }

    @Bean
    public Queue shopEventsQueue() {
        return new Queue(SHOP_EVENTS_QUEUE, true);
    }

    @Bean
    public Binding userRegisteredBinding(Queue shopEventsQueue, TopicExchange shopEventsExchange) {
        return BindingBuilder.bind(shopEventsQueue)
                .to(shopEventsExchange)
                .with(ShopEvents.USER_REGISTERED);
    }

    @Bean
    public Binding orderCreatedBinding(Queue shopEventsQueue, TopicExchange shopEventsExchange) {
        return BindingBuilder.bind(shopEventsQueue)
                .to(shopEventsExchange)
                .with(ShopEvents.ORDER_CREATED);
    }

    @Bean
    public Binding orderCancelledBinding(Queue shopEventsQueue, TopicExchange shopEventsExchange) {
        return BindingBuilder.bind(shopEventsQueue)
                .to(shopEventsExchange)
                .with(ShopEvents.ORDER_CANCELLED);
    }

    @Bean
    public Binding orderStatusChangedBinding(Queue shopEventsQueue, TopicExchange shopEventsExchange) {
        return BindingBuilder.bind(shopEventsQueue)
                .to(shopEventsExchange)
                .with(ShopEvents.ORDER_STATUS_CHANGED);
    }

    @Bean
    public Binding paymentCompletedBinding(Queue shopEventsQueue, TopicExchange shopEventsExchange) {
        return BindingBuilder.bind(shopEventsQueue)
                .to(shopEventsExchange)
                .with(ShopEvents.PAYMENT_COMPLETED);
    }

    @Bean
    public Binding paymentFailedBinding(Queue shopEventsQueue, TopicExchange shopEventsExchange) {
        return BindingBuilder.bind(shopEventsQueue)
                .to(shopEventsExchange)
                .with(ShopEvents.PAYMENT_FAILED);
    }

    @Bean
    public MessageConverter jacksonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
