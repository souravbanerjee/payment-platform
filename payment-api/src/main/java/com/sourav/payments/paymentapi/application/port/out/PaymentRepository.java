package com.sourav.payments.paymentapi.application.port.out;

import com.sourav.payments.paymentapi.domain.IdempotencyKey;
import com.sourav.payments.paymentapi.domain.Payment;
import com.sourav.payments.paymentapi.domain.PaymentId;

import java.util.Optional;

/** Driven port: how the application stores and loads payments, independent of the database technology. */
public interface PaymentRepository {

    /**
     * Stores a new payment, or the new status of an existing one.
     *
     * @throws DuplicateIdempotencyKeyException if another payment already has the same idempotency key
     */
    void save(Payment payment);

    Optional<Payment> findById(PaymentId id);

    Optional<Payment> findByIdempotencyKey(IdempotencyKey key);
}
