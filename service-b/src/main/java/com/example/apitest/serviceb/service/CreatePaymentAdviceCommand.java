package com.example.apitest.serviceb.service;

import java.math.BigDecimal;

public record CreatePaymentAdviceCommand(String token, String inquiryId, BigDecimal amount, String currency, String paymentMethod) {
}

