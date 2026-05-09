package com.example.apitest.serviceb.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

@Component
public class EventReplies {
    private final ObjectMapper objectMapper;

    public EventReplies(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public EventEnvelope success(String eventType, String correlationId, Object payload) {
        JsonNode payloadNode = objectMapper.valueToTree(payload);
        return new EventEnvelope(eventType, correlationId, true, payloadNode, null);
    }

    public EventEnvelope failure(String eventType, String correlationId, String code, String message) {
        return new EventEnvelope(eventType, correlationId, false, null, new EventError(code, message));
    }
}
