package com.sourav.payments.paymentapi.adapter.out.messaging;

import com.sourav.payments.paymentapi.application.port.out.EventNotPublishedException;
import com.sourav.payments.paymentapi.application.port.out.EventPublisher;
import com.sourav.payments.paymentapi.application.port.out.OutboxEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import static com.sourav.payments.paymentapi.adapter.out.messaging.MessagingConstants.TOPIC_PAYMENTS_CREATED;

/** Implements the {@link EventPublisher} port: sends events to Kafka. */
@Component
class KafkaEventPublisher implements EventPublisher {

    private final KafkaTemplate<String, String> kafka;

    KafkaEventPublisher(KafkaTemplate<String, String> kafka) {
        this.kafka = kafka;
    }

    /** The payment id is the key, so all events of one payment go to the same partition and stay in order. */
    @Override
    public void publish(OutboxEvent event) {
        try {
            // join() waits for the broker's acknowledgement; the producer timeouts limit how long.
            kafka.send(TOPIC_PAYMENTS_CREATED, event.aggregateId().toString(), event.payload()).join();
        } catch (RuntimeException e) {
            // send() and join() report failures with different exception types; all mean "not confirmed".
            throw new EventNotPublishedException(event, e);
        }
    }
}
