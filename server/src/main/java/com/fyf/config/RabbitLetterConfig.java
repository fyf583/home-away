package com.fyf.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitLetterConfig {
    public static final String LETTER_EXCHANGE = "letter.topic.exchange";
    public static final String LETTER_QUEUE = "letter.event.queue";
    public static final String LETTER_QUEUE_EXPIRED = "letter.event.queue.expired";
    public static final String LETTER_ROUTING_KEY = "letter.event";
    public static final String LETTER_ROUTING_KEY_EXPIRED = "letter.event.queue.expired";
    // 死信交换机和队列
    public static final String DLX_EXCHANGE = "dlx.exchange";
    public static final String DLX_QUEUE = "dlx.queue";
    public static final String DLX_ROUTING_KEY = "dlx";

    @Bean
    public TopicExchange letterExchange() {
        return ExchangeBuilder.topicExchange(LETTER_EXCHANGE).durable(true).build();
    }

    // Redis失效重新尝试队列
    @Bean
    public Queue letterQueue() {
        return QueueBuilder.durable(LETTER_QUEUE).build();
    }

    @Bean
    public Binding letterBinding(Queue letterQueue, TopicExchange letterExchange) {
        return BindingBuilder.bind(letterQueue).to(letterExchange).with(LETTER_ROUTING_KEY);
    }

    // 信件存放24小时队列
    @Bean
    public Queue letterQueueExpired() {
        return QueueBuilder.durable(LETTER_QUEUE_EXPIRED)
                .withArgument("x-dead-letter-exchange",DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key",DLX_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding letterBindingExpired(Queue letterQueueExpired, TopicExchange letterExchange) {
        return BindingBuilder.bind(letterQueueExpired).to(letterExchange).with(LETTER_ROUTING_KEY_EXPIRED);
    }

    // 死信交换机和队列
    @Bean
    public DirectExchange dlxExchange() {
        return ExchangeBuilder.directExchange(DLX_EXCHANGE).durable(true).build();
    }

    @Bean
    public Queue dlxQueue() {
        return QueueBuilder.durable(DLX_QUEUE).build();
    }

    @Bean
    public Binding dlxBinding(Queue dlxQueue, DirectExchange dlxExchange) {
        return BindingBuilder.bind(dlxQueue).to(dlxExchange).with(DLX_ROUTING_KEY);
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory factory, Jackson2JsonMessageConverter messageConverter) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(factory);
        rabbitTemplate.setMessageConverter(messageConverter);
        return rabbitTemplate;
    }
}
