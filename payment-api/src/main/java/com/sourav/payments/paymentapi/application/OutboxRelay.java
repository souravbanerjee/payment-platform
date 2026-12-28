package com.sourav.payments.paymentapi.application;

import com.sourav.payments.paymentapi.application.port.out.EventNotPublishedException;
import com.sourav.payments.paymentapi.application.port.out.EventPublisher;
import com.sourav.payments.paymentapi.application.port.out.PaymentOutbox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import static com.sourav.payments.paymentapi.application.ApplicationConstants.LOG_EVENT_PUBLISHED;
import static com.sourav.payments.paymentapi.application.ApplicationConstants.LOG_RELAY_STOPPED;

/** Use case: publish the events that are waiting in the outbox. */
@Service
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final PaymentOutbox outbox;
    private final EventPublisher publisher;

    OutboxRelay(PaymentOutbox outbox, EventPublisher publisher) {
        this.outbox = outbox;
        this.publisher = publisher;
    }

    /**
     * Publishes one batch, oldest event first.
     *
     * <p>Delivery is at least once: if the application crashes after a send but before the commit, the
     * event is still unpublished in the database and is sent again. Consumers must ignore event ids
     * they have already handled.
     */
    @Transactional
    public void publishBatch(int batchSize) {
        for (var event : outbox.lockUnpublished(batchSize)) {
            try {
                publisher.publish(event);
            } catch (EventNotPublishedException e) {
                // Stop, so no later event of the same payment overtakes this one. Earlier marks are still committed.
                // The root cause says what went wrong. No stack trace: this repeats in every run while the broker is down.
                log.warn(LOG_RELAY_STOPPED, event.id(), NestedExceptionUtils.getMostSpecificCause(e).getMessage());
                return;
            }
            outbox.markPublished(event, Instant.now());
            log.debug(LOG_EVENT_PUBLISHED, event.id(), event.aggregateId());
        }
    }
}
