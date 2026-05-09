package com.example.apitest.serviceb.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "payment_advices")
public class PaymentAdvice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "inquiry_id", nullable = false)
    private String inquiryId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "payment_method", nullable = false)
    private String paymentMethod;

    @Column(name = "payment_status", nullable = false)
    private String paymentStatus;

    @Column(name = "advice_message", nullable = false, length = 500)
    private String adviceMessage;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected PaymentAdvice() {
    }

    public PaymentAdvice(Long userId, String inquiryId, BigDecimal amount, String currency, String paymentMethod, String paymentStatus, String adviceMessage) {
        this.userId = userId;
        this.inquiryId = inquiryId;
        this.amount = amount;
        this.currency = currency;
        this.paymentMethod = paymentMethod;
        this.paymentStatus = paymentStatus;
        this.adviceMessage = adviceMessage;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public String getInquiryId() { return inquiryId; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getPaymentStatus() { return paymentStatus; }
    public String getAdviceMessage() { return adviceMessage; }
    public Instant getCreatedAt() { return createdAt; }
}

