package com.example.apitest.servicea.messaging;

import com.fasterxml.jackson.databind.JsonNode;

public record EventEnvelope(
        String eventType,
        String correlationId,
        Boolean success,
        JsonNode payload,
        EventError error
) {
    public static EventEnvelope request(String eventType, String correlationId, JsonNode payload) {
        return new EventEnvelope(eventType, correlationId, null, payload, null);
    }
}
