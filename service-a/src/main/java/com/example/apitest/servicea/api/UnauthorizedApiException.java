package com.example.apitest.servicea.api;

public class UnauthorizedApiException extends RuntimeException {
    public UnauthorizedApiException(String message) {
        super(message);
    }
}
