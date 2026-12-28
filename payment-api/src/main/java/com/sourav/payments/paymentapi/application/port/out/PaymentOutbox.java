package com.sourav.payments.paymentapi.application.port.out;

import com.sourav.payments.paymentapi.domain.Payment;

/** Driven port: records payment events that are published later. */
public interface PaymentOutbox {

    /** Records that the payment was created. Must be called in the transaction that stores the payment. */
    void addPaymentCreated(Payment payment);
}
