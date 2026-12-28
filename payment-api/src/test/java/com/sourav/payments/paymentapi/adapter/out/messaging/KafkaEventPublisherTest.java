package com.sourav.payments.paymentapi.adapter.out.messaging;

import com.sourav.payments.paymentapi.application.port.out.EventNotPublishedException;
import com.sourav.payments.paymentapi.application.port.out.OutboxEvent;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

/** Checks how sends are confirmed and failures are reported. Kafka itself is not involved. */
class KafkaEventPublisherTest {

    private static final String TOPIC = "payments.created";
    private static final OutboxEvent EVENT = new OutboxEvent(1, UUID.randomUUID(), "{\"amount\": 10}");
    private static final String KEY = EVENT.aggregateId().toString();

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
    private final KafkaEventPublisher publisher = new KafkaEventPublisher(kafka);

    @Test
    void returnsOnlyAfterTheBrokerAcknowledged() {
        var acknowledgement = new CompletableFuture<SendResult<String, String>>();
        given(kafka.send(TOPIC, KEY, EVENT.payload())).willReturn(acknowledgement);

        var publishing = CompletableFuture.runAsync(() -> publisher.publish(EVENT));

        assertThatThrownBy(() -> publishing.get(200, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
        acknowledgement.complete(null);
        assertThat(publishing).succeedsWithin(5, TimeUnit.SECONDS);
    }

    @Test
    void missingAcknowledgementIsReported() {
        given(kafka.send(TOPIC, KEY, EVENT.payload()))
                .willReturn(CompletableFuture.failedFuture(new IllegalStateException("no acknowledgement")));

        assertThatThrownBy(() -> publisher.publish(EVENT)).isInstanceOf(EventNotPublishedException.class);
    }

    @Test
    void rejectedSendIsReported() {
        given(kafka.send(TOPIC, KEY, EVENT.payload())).willThrow(new KafkaException("broker not reachable"));

        assertThatThrownBy(() -> publisher.publish(EVENT)).isInstanceOf(EventNotPublishedException.class);
    }
}
