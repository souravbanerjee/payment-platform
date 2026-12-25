package com.sourav.payments.paymentapi.application.port.out;

import static com.sourav.payments.paymentapi.application.ApplicationConstants.MSG_DUPLICATE_IDEMPOTENCY_KEY;

/** Thrown when a new payment cannot be stored because another payment already has its idempotency key. */
public class DuplicateIdempotencyKeyException extends RuntimeException {

    public DuplicateIdempotencyKeyException(Throwable cause) {
        super(MSG_DUPLICATE_IDEMPOTENCY_KEY, cause);
    }
}
