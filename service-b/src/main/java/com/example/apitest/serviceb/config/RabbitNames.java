package com.example.apitest.serviceb.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.rabbitmq")
public record RabbitNames(
        String requestExchange,
        String responseExchange,
        String responseRoutingKey,
        String loginQueue,
        String loginRoutingKey,
        String paymentAdviceQueue,
        String paymentAdviceRoutingKey
) {
}

