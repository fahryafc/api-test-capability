package com.example.apitest.serviceb.messaging;

import com.example.apitest.serviceb.config.RabbitNames;
import com.example.apitest.serviceb.service.AuthService;
import com.example.apitest.serviceb.service.PaymentAdviceService;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class RabbitMessageHandler {
    private final RabbitTemplate rabbitTemplate;
    private final RabbitNames names;
    private final AuthService authService;
    private final PaymentAdviceService paymentAdviceService;

    public RabbitMessageHandler(
            RabbitTemplate rabbitTemplate,
            RabbitNames names,
            AuthService authService,
            PaymentAdviceService paymentAdviceService
    ) {
        this.rabbitTemplate = rabbitTemplate;
        this.names = names;
        this.authService = authService;
        this.paymentAdviceService = paymentAdviceService;
    }

    @RabbitListener(queues = "${app.rabbitmq.login-queue}")
    public void handleLogin(EventEnvelope request) {
        publish(authService.login(request));
    }

    @RabbitListener(queues = "${app.rabbitmq.payment-advice-queue}")
    public void handlePaymentAdvice(EventEnvelope request) {
        publish(paymentAdviceService.createPaymentAdvice(request));
    }

    private void publish(EventEnvelope reply) {
        MessagePostProcessor headers = message -> {
            message.getMessageProperties().setCorrelationId(reply.correlationId());
            return message;
        };
        rabbitTemplate.convertAndSend(names.responseExchange(), names.responseRoutingKey(), reply, headers);
    }
}

