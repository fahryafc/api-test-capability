package com.example.apitest.serviceb.service;

import java.time.Instant;

public record LoginResult(String token, Instant expiresAt, UserDto user) {
}
