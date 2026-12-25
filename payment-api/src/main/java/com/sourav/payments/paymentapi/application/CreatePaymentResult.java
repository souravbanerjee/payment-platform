package com.sourav.payments.paymentapi.application;

import com.sourav.payments.paymentapi.domain.Payment;

/** Outcome of a create request: a new payment, or the original one when the idempotency key was already used. */
public record CreatePaymentResult(Payment payment, boolean created) {
}
