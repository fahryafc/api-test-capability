package com.example.apitest.servicea.api;

import com.example.apitest.servicea.messaging.EventError;

public record ErrorResponse(EventError error) {
}
