package com.sourav.payments.paymentapi.domain;

/** Thrown when a payment would violate a domain rule. */
public class InvalidPaymentException extends RuntimeException {

    public InvalidPaymentException(String message) {
        super(message);
    }
}
