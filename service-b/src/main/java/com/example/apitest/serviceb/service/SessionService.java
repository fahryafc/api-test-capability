package com.example.apitest.serviceb.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class SessionService {
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Duration sessionTtl;
    private final SecureRandom secureRandom = new SecureRandom();

    public SessionService(
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            @Value("${app.session-ttl}") Duration sessionTtl
    ) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.sessionTtl = sessionTtl;
    }

    public CreatedSession create(SessionData sessionData) {
        try {
            String token = randomToken();
            String redisKey = sessionKey(token);
            String value = objectMapper.writeValueAsString(sessionData);
            redisTemplate.opsForValue().set(redisKey, value, sessionTtl);
            return new CreatedSession(token, sessionTtl);
        } catch (Exception ex) {
            throw new SessionStorageException("could not store session", ex);
        }
    }

    public Optional<SessionData> find(String token) {
        try {
            String value = redisTemplate.opsForValue().get(sessionKey(token));
            if (value == null) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(value, SessionData.class));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    public void trackFailedLogin(String email) {
        String key = "auth:login_attempts:" + email;
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, Duration.ofMinutes(15));
        }
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private String sessionKey(String token) {
        return "auth:session:" + token;
    }

    public record CreatedSession(String token, Duration ttl) {
    }
}
