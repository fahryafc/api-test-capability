package com.example.apitest.serviceb.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@EnableRabbit
@Configuration
@EnableConfigurationProperties(RabbitNames.class)
public class RabbitConfig {
    @Bean
    TopicExchange requestExchange(RabbitNames names) {
        return new TopicExchange(names.requestExchange(), true, false);
    }

    @Bean
    TopicExchange responseExchange(RabbitNames names) {
        return new TopicExchange(names.responseExchange(), true, false);
    }

    @Bean
    Queue loginQueue(RabbitNames names) {
        return new Queue(names.loginQueue(), true);
    }

    @Bean
    Queue paymentAdviceQueue(RabbitNames names) {
        return new Queue(names.paymentAdviceQueue(), true);
    }

    @Bean
    Binding loginBinding(Queue loginQueue, TopicExchange requestExchange, RabbitNames names) {
        return BindingBuilder.bind(loginQueue).to(requestExchange).with(names.loginRoutingKey());
    }

    @Bean
    Binding paymentAdviceBinding(Queue paymentAdviceQueue, TopicExchange requestExchange, RabbitNames names) {
        return BindingBuilder.bind(paymentAdviceQueue).to(requestExchange).with(names.paymentAdviceRoutingKey());
    }

    @Bean
    Jackson2JsonMessageConverter messageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    @Bean
    RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, Jackson2JsonMessageConverter converter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(converter);
        return template;
    }

    @Bean
    SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory,
            Jackson2JsonMessageConverter converter
    ) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(converter);
        factory.setDefaultRequeueRejected(false);
        return factory;
    }
}

