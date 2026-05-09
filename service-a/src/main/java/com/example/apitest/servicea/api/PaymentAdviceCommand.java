package com.example.apitest.servicea.api;

import java.math.BigDecimal;

public record PaymentAdviceCommand(
        String token,
        String inquiryId,
        BigDecimal amount,
        String currency,
        String paymentMethod
) {
}

