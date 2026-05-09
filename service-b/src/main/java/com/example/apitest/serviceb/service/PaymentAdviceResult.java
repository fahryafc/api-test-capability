package com.example.apitest.serviceb.service;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentAdviceResult(Long id, String inquiryId, BigDecimal amount, String currency, String paymentMethod, String paymentStatus, String adviceMessage, Instant createdAt) {
}

