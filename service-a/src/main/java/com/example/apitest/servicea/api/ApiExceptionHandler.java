package com.example.apitest.servicea.api;

import com.example.apitest.servicea.messaging.EventError;
import com.example.apitest.servicea.messaging.ServiceReplyException;
import com.example.apitest.servicea.messaging.ServiceTimeoutException;
import com.example.apitest.servicea.messaging.ServiceUnavailableException;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorResponse> validation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + " " + error.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErrorResponse> invalidJson(HttpMessageNotReadableException ex) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_JSON", "request body is invalid JSON");
    }

    @ExceptionHandler(UnauthorizedApiException.class)
    ResponseEntity<ErrorResponse> unauthorized(UnauthorizedApiException ex) {
        return error(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", ex.getMessage());
    }

    @ExceptionHandler(ServiceReplyException.class)
    ResponseEntity<ErrorResponse> serviceReply(ServiceReplyException ex) {
        EventError error = ex.error();
        HttpStatus status = switch (error.code()) {
            case "INVALID_CREDENTIALS", "UNAUTHORIZED", "TOKEN_EXPIRED" -> HttpStatus.UNAUTHORIZED;
            case "VALIDATION_ERROR", "INVALID_MESSAGE" -> HttpStatus.BAD_REQUEST;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        return ResponseEntity.status(status).body(new ErrorResponse(error));
    }

    @ExceptionHandler(ServiceTimeoutException.class)
    ResponseEntity<ErrorResponse> timeout(ServiceTimeoutException ex) {
        return error(HttpStatus.GATEWAY_TIMEOUT, "SERVICE_UNAVAILABLE", "downstream service did not respond in time");
    }

    @ExceptionHandler(ServiceUnavailableException.class)
    ResponseEntity<ErrorResponse> unavailable(ServiceUnavailableException ex) {
        return error(HttpStatus.BAD_GATEWAY, "SERVICE_UNAVAILABLE", "RabbitMQ request failed");
    }

    private ResponseEntity<ErrorResponse> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(new ErrorResponse(new EventError(code, message)));
    }
}
