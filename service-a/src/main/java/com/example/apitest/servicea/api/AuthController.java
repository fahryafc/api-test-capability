package com.example.apitest.servicea.api;

import com.example.apitest.servicea.config.RabbitNames;
import com.example.apitest.servicea.messaging.RabbitRpcClient;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.Valid;
import java.util.Locale;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final RabbitRpcClient rpcClient;
    private final RabbitNames names;

    public AuthController(RabbitRpcClient rpcClient, RabbitNames names) {
        this.rpcClient = rpcClient;
        this.names = names;
    }

    @PostMapping("/login")
    public ResponseEntity<JsonNode> login(@Valid @RequestBody LoginRequest request) {
        LoginRequest normalized = new LoginRequest(
                request.email().trim().toLowerCase(Locale.ROOT),
                request.password()
        );
        JsonNode response = rpcClient.request("auth.login.request", names.loginRoutingKey(), normalized);
        return ResponseEntity.ok(response);
    }
}
