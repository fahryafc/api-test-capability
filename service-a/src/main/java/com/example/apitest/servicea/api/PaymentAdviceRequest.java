package com.example.apitest.servicea.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record PaymentAdviceRequest(
        @NotBlank String inquiryId,
        @DecimalMin ("0.01") BigDecimal amount,
        @NotBlank String currency,
        @NotBlank String paymentMethod
) {
}

