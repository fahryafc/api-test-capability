package com.example.apitest.serviceb.service;

import com.example.apitest.serviceb.domain.PaymentAdvice;
import com.example.apitest.serviceb.messaging.EventEnvelope;
import com.example.apitest.serviceb.messaging.EventReplies;
import com.example.apitest.serviceb.repository.PaymentAdviceRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class PaymentAdviceService {
    private final PaymentAdviceRepository paymentAdviceRepository;
    private final SessionService sessionService;
    private final EventReplies replies;
    private final ObjectMapper objectMapper;

    public PaymentAdviceService(PaymentAdviceRepository paymentAdviceRepository, SessionService sessionService, EventReplies replies, ObjectMapper objectMapper) {
        this.paymentAdviceRepository = paymentAdviceRepository;
        this.sessionService = sessionService;
        this.replies = replies;
        this.objectMapper = objectMapper;
    }

    public EventEnvelope createPaymentAdvice(EventEnvelope request) {
        CreatePaymentAdviceCommand command;
        try {
            command = objectMapper.treeToValue(request.payload(), CreatePaymentAdviceCommand.class);
        } catch (Exception ex) {
            return replies.failure("payments.advice.result", request.correlationId(), "INVALID_MESSAGE", "payment advice payload is invalid");
        }

        if (command.token() == null || command.token().isBlank()) {
            return replies.failure("payments.advice.result", request.correlationId(), "UNAUTHORIZED", "missing token");
        }

        String inquiryId = command.inquiryId() == null ? "" : command.inquiryId().trim();
        String currency = command.currency() == null ? "" : command.currency().trim().toUpperCase(Locale.ROOT);
        String paymentMethod = command.paymentMethod() == null ? "" : command.paymentMethod().trim().toUpperCase(Locale.ROOT);
        BigDecimal amount = command.amount();
        if (inquiryId.isBlank() || currency.isBlank() || paymentMethod.isBlank() || amount == null || amount.compareTo(new BigDecimal("0.01")) < 0) {
            return replies.failure("payments.advice.result", request.correlationId(), "VALIDATION_ERROR", "inquiryId, amount, currency, and paymentMethod are required; amount must be at least 0.01");
        }

        SessionData session = sessionService.find(command.token()).orElse(null);
        if (session == null) {
            return replies.failure("payments.advice.result", request.correlationId(), "UNAUTHORIZED", "token is invalid or expired");
        }

        try {
            String adviceMessage = "Payment advice generated for inquiry " + inquiryId + " using " + paymentMethod;
            PaymentAdvice paymentAdvice = paymentAdviceRepository.save(new PaymentAdvice(session.userId(), inquiryId, amount, currency, paymentMethod, "ADVISED", adviceMessage));
            PaymentAdviceResult result = new PaymentAdviceResult(paymentAdvice.getId(), paymentAdvice.getInquiryId(), paymentAdvice.getAmount(), paymentAdvice.getCurrency(), paymentAdvice.getPaymentMethod(), paymentAdvice.getPaymentStatus(), paymentAdvice.getAdviceMessage(), paymentAdvice.getCreatedAt());
            return replies.success("payments.advice.result", request.correlationId(), result);
        } catch (Exception ex) {
            return replies.failure("payments.advice.result", request.correlationId(), "SERVICE_ERROR", "could not create payment advice");
        }
    }
}

