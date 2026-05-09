package com.example.apitest.serviceb.repository;

import com.example.apitest.serviceb.domain.PaymentAdvice;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentAdviceRepository extends JpaRepository<PaymentAdvice, Long> {
}

