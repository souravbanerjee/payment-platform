package com.sourav.payments.paymentapi.application;

import com.sourav.payments.paymentapi.domain.PaymentId;

import static com.sourav.payments.paymentapi.application.ApplicationConstants.MSG_PAYMENT_NOT_FOUND;

/** Thrown when no payment exists for the requested id. */
public class PaymentNotFoundException extends RuntimeException {

    public PaymentNotFoundException(PaymentId id) {
        super(MSG_PAYMENT_NOT_FOUND.formatted(id));
    }
}
