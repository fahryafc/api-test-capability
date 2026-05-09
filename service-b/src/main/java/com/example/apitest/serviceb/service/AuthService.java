package com.example.apitest.serviceb.service;

import com.example.apitest.serviceb.domain.UserAccount;
import com.example.apitest.serviceb.messaging.EventEnvelope;
import com.example.apitest.serviceb.messaging.EventReplies;
import com.example.apitest.serviceb.repository.UserAccountRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserAccountRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessionService sessionService;
    private final EventReplies replies;
    private final ObjectMapper objectMapper;

    public AuthService(
            UserAccountRepository userRepository,
            PasswordEncoder passwordEncoder,
            SessionService sessionService,
            EventReplies replies,
            ObjectMapper objectMapper
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.sessionService = sessionService;
        this.replies = replies;
        this.objectMapper = objectMapper;
    }

    public EventEnvelope login(EventEnvelope request) {
        LoginRequest payload;
        try {
            payload = objectMapper.treeToValue(request.payload(), LoginRequest.class);
        } catch (Exception ex) {
            return replies.failure("auth.login.result", request.correlationId(), "INVALID_MESSAGE", "login payload is invalid");
        }

        String email = normalize(payload.email());
        if (email.isBlank() || payload.password() == null || payload.password().isBlank()) {
            return replies.failure("auth.login.result", request.correlationId(), "VALIDATION_ERROR", "email and password are required");
        }

        UserAccount user = userRepository.findByEmail(email).orElse(null);
        if (user == null || !passwordEncoder.matches(payload.password(), user.getPasswordHash())) {
            sessionService.trackFailedLogin(email);
            return replies.failure("auth.login.result", request.correlationId(), "INVALID_CREDENTIALS", "email or password is incorrect");
        }

        try {
            SessionData sessionData = new SessionData(user.getId(), user.getEmail(), user.getName(), Instant.now());
            SessionService.CreatedSession createdSession = sessionService.create(sessionData);
            LoginResult result = new LoginResult(
                    createdSession.token(),
                    Instant.now().plus(createdSession.ttl()),
                    new UserDto(user.getId(), user.getEmail(), user.getName())
            );
            return replies.success("auth.login.result", request.correlationId(), result);
        } catch (SessionStorageException ex) {
            return replies.failure("auth.login.result", request.correlationId(), "SERVICE_ERROR", "could not store session");
        }
    }

    private String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
