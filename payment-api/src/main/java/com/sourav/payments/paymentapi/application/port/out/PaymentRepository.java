package com.sourav.payments.paymentapi.application.port.out;

import com.sourav.payments.paymentapi.domain.Payment;
import com.sourav.payments.paymentapi.domain.PaymentId;

import java.util.Optional;

/** Driven port: how the application stores and loads payments, independent of the database technology. */
public interface PaymentRepository {

    void save(Payment payment);

    Optional<Payment> findById(PaymentId id);
}
