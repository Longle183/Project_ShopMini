package com.shopmini.catalog.config;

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

    public static final String ORDER_CANCELLED_QUEUE = "catalog.order.cancelled.queue";

    @Bean
    public TopicExchange shopEventsExchange() {
        return new TopicExchange(ShopEvents.EXCHANGE, true, false);
    }

    @Bean
    public Queue orderCancelledQueue() {
        return new Queue(ORDER_CANCELLED_QUEUE, true);
    }

    @Bean
    public Binding orderCancelledBinding(Queue orderCancelledQueue, TopicExchange shopEventsExchange) {
        return BindingBuilder.bind(orderCancelledQueue)
                .to(shopEventsExchange)
                .with(ShopEvents.ORDER_CANCELLED);
    }

    @Bean
    public MessageConverter jacksonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
