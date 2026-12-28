package com.sourav.payments.paymentapi.application.port.out;

import com.sourav.payments.paymentapi.domain.Payment;

import java.time.Instant;
import java.util.List;

/** Driven port: records payment events, and hands them out to be published later. */
public interface PaymentOutbox {

    /** Records that the payment was created. Must be called in the transaction that stores the payment. */
    void addPaymentCreated(Payment payment);

    /**
     * Returns the oldest unpublished events in the order they were recorded, and locks them until the
     * current transaction ends. Another caller waits for the lock, so it cannot get the same events.
     */
    List<OutboxEvent> lockUnpublished(int limit);

    /** Marks an event as published. Must be called in the transaction that locked it. */
    void markPublished(OutboxEvent event, Instant publishedAt);
}
