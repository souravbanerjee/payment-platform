package com.sourav.payments.paymentapi.domain;

import static com.sourav.payments.paymentapi.domain.DomainConstants.FIELD_VALUE;

import java.util.Objects;
import java.util.UUID;

public record PaymentId(UUID value) {

    public PaymentId {
        Objects.requireNonNull(value, FIELD_VALUE);
    }

    public static PaymentId newId() {
        return new PaymentId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
