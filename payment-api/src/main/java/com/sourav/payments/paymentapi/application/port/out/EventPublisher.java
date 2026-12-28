package com.sourav.payments.paymentapi.application.port.out;

/** Driven port: sends events to other services, independent of the messaging technology. */
public interface EventPublisher {

    /**
     * Returns only after the event was accepted. Events of the same aggregate keep their order.
     *
     * @throws EventNotPublishedException if the event was not accepted
     */
    void publish(OutboxEvent event);
}
