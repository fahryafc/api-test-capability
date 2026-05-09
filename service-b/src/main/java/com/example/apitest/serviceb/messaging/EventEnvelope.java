package com.example.apitest.serviceb.messaging;

import com.fasterxml.jackson.databind.JsonNode;

public record EventEnvelope(
        String eventType,
        String correlationId,
        Boolean success,
        JsonNode payload,
        EventError error
) {
}
