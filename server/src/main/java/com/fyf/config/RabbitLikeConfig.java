package com.fyf.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitLikeConfig {
    public static final String LIKE_EXCHANGE = "like.topic.exchange";
    public static final String LIKE_QUEUE = "like.event.queue";
    public static final String LIKE_ROUTING_KEY = "like.event";

    @Bean("batchContainerFactory")
    public SimpleRabbitListenerContainerFactory batchContainerFactory(ConnectionFactory connectionFactory){
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setConsumerBatchEnabled(true);
        factory.setBatchListener(true);
        factory.setBatchSize(100);
        factory.setBatchReceiveTimeout(500L);
        factory.setPrefetchCount(100);
        factory.setAcknowledgeMode(AcknowledgeMode.MANUAL);
        return factory;
    }

    @Bean
    public TopicExchange likeExchange() {
        return ExchangeBuilder.topicExchange(LIKE_EXCHANGE).durable(true).build();
    }

    @Bean
    public Queue likeQueue() {
        return QueueBuilder.durable(LIKE_QUEUE).build();
    }

    @Bean
    public Binding likeBinding(Queue likeQueue, TopicExchange likeExchange) {
        return BindingBuilder.bind(likeQueue).to(likeExchange).with(LIKE_ROUTING_KEY);
    }

}