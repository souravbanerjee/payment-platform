package com.sourav.payments.paymentapi.application;

import java.math.BigDecimal;

/** Input for creating a payment, independent of how it arrived (REST today, maybe Kafka later). */
public record CreatePaymentCommand(
        BigDecimal amount,
        String currency,
        String debtorAccount,
        String creditorAccount) {
}
