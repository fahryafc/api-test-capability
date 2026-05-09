package com.example.apitest.serviceb.service;

import java.time.Instant;

public record SessionData(Long userId, String email, String name, Instant issuedAt) {
}
