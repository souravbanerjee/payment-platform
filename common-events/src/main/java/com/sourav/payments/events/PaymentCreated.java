package com.sourav.payments.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Published by payment-api when a payment is accepted (week 3: via the outbox). */
public record PaymentCreated(
        UUID eventId,
        UUID paymentId,
        BigDecimal amount,
        String currency,
        String debtorAccount,
        String creditorAccount,
        Instant occurredAt) {
}
