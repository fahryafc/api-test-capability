package com.example.apitest.servicea.messaging;

import com.example.apitest.servicea.config.RabbitNames;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class RabbitRpcClient {
    private final RabbitTemplate rabbitTemplate;
    private final RabbitNames names;
    private final ObjectMapper objectMapper;
    private final Duration requestTimeout;
    private final Map<String, CompletableFuture<EventEnvelope>> pending = new ConcurrentHashMap<>();

    public RabbitRpcClient(
            RabbitTemplate rabbitTemplate,
            RabbitNames names,
            ObjectMapper objectMapper,
            @Value("${app.request-timeout}") Duration requestTimeout
    ) {
        this.rabbitTemplate = rabbitTemplate;
        this.names = names;
        this.objectMapper = objectMapper;
        this.requestTimeout = requestTimeout;
    }

    public JsonNode request(String eventType, String routingKey, Object payload) {
        String correlationId = UUID.randomUUID().toString().replace("-", "");
        CompletableFuture<EventEnvelope> future = new CompletableFuture<>();
        pending.put(correlationId, future);

        JsonNode payloadNode = objectMapper.valueToTree(payload);
        EventEnvelope envelope = EventEnvelope.request(eventType, correlationId, payloadNode);
        MessagePostProcessor headers = message -> {
            message.getMessageProperties().setCorrelationId(correlationId);
            message.getMessageProperties().setReplyTo(names.responseRoutingKey());
            return message;
        };

        try {
            rabbitTemplate.convertAndSend(names.requestExchange(), routingKey, envelope, headers);
            EventEnvelope reply = future.get(requestTimeout.toMillis(), TimeUnit.MILLISECONDS);
            if (!Boolean.TRUE.equals(reply.success())) {
                throw new ServiceReplyException(reply.error());
            }
            return reply.payload();
        } catch (ServiceReplyException ex) {
            throw ex;
        } catch (TimeoutException ex) {
            throw new ServiceTimeoutException("downstream service did not respond in time", ex);
        } catch (Exception ex) {
            throw new ServiceUnavailableException("could not publish or receive RabbitMQ message", ex);
        } finally {
            pending.remove(correlationId);
        }
    }

    @RabbitListener(queues = "${app.rabbitmq.response-queue}")
    public void handleReply(EventEnvelope reply) {
        CompletableFuture<EventEnvelope> future = pending.remove(reply.correlationId());
        if (future != null) {
            future.complete(reply);
        }
    }
}
