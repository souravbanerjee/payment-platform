package com.sourav.payments.paymentapi.application;

import com.sourav.payments.paymentapi.domain.IdempotencyKey;

import java.math.BigDecimal;

/** Input for creating a payment, independent of how it arrived (REST today, maybe Kafka later). */
public record CreatePaymentCommand(
        IdempotencyKey idempotencyKey,
        BigDecimal amount,
        String currency,
        String debtorAccount,
        String creditorAccount) {
}
