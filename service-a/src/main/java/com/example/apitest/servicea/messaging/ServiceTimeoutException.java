package com.example.apitest.servicea.messaging;

public class ServiceTimeoutException extends RuntimeException {
    public ServiceTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}
