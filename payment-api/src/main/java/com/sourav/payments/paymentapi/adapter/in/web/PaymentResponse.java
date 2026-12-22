package com.sourav.payments.paymentapi.adapter.in.web;

import com.sourav.payments.paymentapi.domain.Payment;
import com.sourav.payments.paymentapi.domain.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

record PaymentResponse(
        UUID id,
        BigDecimal amount,
        String currency,
        String debtorAccount,
        String creditorAccount,
        PaymentStatus status,
        Instant createdAt,
        Instant updatedAt) {

    static PaymentResponse from(Payment payment) {
        return new PaymentResponse(
                payment.id().value(),
                payment.money().amount(),
                payment.money().currency().getCurrencyCode(),
                payment.debtorAccount(),
                payment.creditorAccount(),
                payment.status(),
                payment.createdAt(),
                payment.updatedAt());
    }
}
