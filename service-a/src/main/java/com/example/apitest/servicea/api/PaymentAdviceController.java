package com.example.apitest.servicea.api;

import com.example.apitest.servicea.config.RabbitNames;
import com.example.apitest.servicea.messaging.RabbitRpcClient;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import java.util.Locale;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/payment-advice")
public class PaymentAdviceController {
    private final RabbitRpcClient rpcClient;
    private final RabbitNames names;

    public PaymentAdviceController(RabbitRpcClient rpcClient, RabbitNames names) {
        this.rpcClient = rpcClient;
        this.names = names;
    }

    @PostMapping
    public ResponseEntity<JsonNode> createPaymentAdvice(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody PaymentAdviceRequest request
    ) {
        String token = bearerToken(authorization);
        if (token == null) {
            throw new UnauthorizedApiException("missing bearer token");
        }

        PaymentAdviceCommand command = new PaymentAdviceCommand(
                token,
                request.inquiryId().trim(),
                request.amount(),
                request.currency().trim().toUpperCase(Locale.ROOT),
                request.paymentMethod().trim().toUpperCase(Locale.ROOT)
        );
        JsonNode response = rpcClient.request("payments.advice.request", names.paymentAdviceRoutingKey(), command);
        return ResponseEntity.ok(response);
    }

    private String bearerToken(String authorization) {
        if (authorization == null || authorization.isBlank()) {
            return null;
        }
        String[] parts = authorization.trim().split("\\s+");
        if (parts.length != 2 || !"Bearer".equalsIgnoreCase(parts[0])) {
            return null;
        }
        return parts[1];
    }
}

