package com.sourav.payments.paymentapi.application;

import static com.sourav.payments.paymentapi.application.ApplicationConstants.MSG_IDEMPOTENCY_KEY_REUSED;

/** Thrown when an idempotency key was already used for a payment with different details. */
public class IdempotencyKeyReusedException extends RuntimeException {

    public IdempotencyKeyReusedException() {
        super(MSG_IDEMPOTENCY_KEY_REUSED);
    }
}
