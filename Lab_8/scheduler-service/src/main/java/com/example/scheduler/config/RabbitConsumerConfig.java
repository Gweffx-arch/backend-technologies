package com.example.scheduler.config;

import com.example.common.event.RabbitMqConstants;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConsumerConfig {

    @Bean
    public TopicExchange bookstoreEventsExchange() {
        return new TopicExchange(RabbitMqConstants.EXCHANGE_NAME, true, false);
    }

    @Bean
    public Queue catalogEventsQueue() {
        return new Queue(RabbitMqConstants.QUEUE_NAME, true);
    }

    @Bean
    public Binding catalogEventsBinding(Queue catalogEventsQueue, TopicExchange bookstoreEventsExchange) {
        return BindingBuilder.bind(catalogEventsQueue)
                .to(bookstoreEventsExchange)
                .with(RabbitMqConstants.ROUTING_KEY_PATTERN);
    }

    @Bean
    public MessageConverter jackson2JsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}