package com.sourav.payments.paymentapi.application;

/** Message and log templates used by the application layer. */
public final class ApplicationConstants {

    public static final String MSG_PAYMENT_NOT_FOUND = "Payment %s not found";
    public static final String MSG_IDEMPOTENCY_KEY_REUSED =
            "The idempotency key was already used for a payment with different details";
    public static final String MSG_DUPLICATE_IDEMPOTENCY_KEY = "A payment with this idempotency key already exists";
    public static final String LOG_PAYMENT_CREATED = "Created payment {} for {} {}";
    public static final String LOG_PAYMENT_ALREADY_EXISTS = "Idempotency key already used, returning payment {}";

    private ApplicationConstants() {
    }
}
