package com.example.apitest.servicea.messaging;

public class ServiceReplyException extends RuntimeException {
    private final EventError error;

    public ServiceReplyException(EventError error) {
        super(error == null ? "request failed" : error.message());
        this.error = error == null ? new EventError("REQUEST_FAILED", "request failed") : error;
    }

    public EventError error() {
        return error;
    }
}
