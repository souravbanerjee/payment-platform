package com.sourav.payments.paymentapi.adapter.in.scheduling;

/** Names of the scheduling settings in application.yml. */
final class SchedulingConstants {

    static final String RELAY_ENABLED = "payment.outbox.relay.enabled";
    static final String RELAY_DELAY = "${payment.outbox.relay.delay}";
    static final String RELAY_BATCH_SIZE = "${payment.outbox.relay.batch-size}";

    private SchedulingConstants() {
    }
}
