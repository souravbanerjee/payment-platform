package com.sourav.payments.paymentapi.adapter.in.scheduling;

import com.sourav.payments.paymentapi.application.OutboxRelay;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import static com.sourav.payments.paymentapi.adapter.in.scheduling.SchedulingConstants.RELAY_BATCH_SIZE;
import static com.sourav.payments.paymentapi.adapter.in.scheduling.SchedulingConstants.RELAY_DELAY;
import static com.sourav.payments.paymentapi.adapter.in.scheduling.SchedulingConstants.RELAY_ENABLED;

/** Runs the outbox relay again and again. The delay starts when the previous run has finished. */
@Component
@ConditionalOnBooleanProperty(RELAY_ENABLED)
class OutboxRelayScheduler {

    private final OutboxRelay relay;
    private final int batchSize;

    OutboxRelayScheduler(OutboxRelay relay, @Value(RELAY_BATCH_SIZE) int batchSize) {
        this.relay = relay;
        this.batchSize = batchSize;
    }

    @Scheduled(fixedDelayString = RELAY_DELAY)
    void publishBatch() {
        relay.publishBatch(batchSize);
    }
}
