package com.example.apitest.servicea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.rabbitmq")
public record RabbitNames(
        String requestExchange,
        String responseExchange,
        String responseQueue,
        String responseRoutingKey,
        String loginRoutingKey,
        String paymentAdviceRoutingKey
) {
}

