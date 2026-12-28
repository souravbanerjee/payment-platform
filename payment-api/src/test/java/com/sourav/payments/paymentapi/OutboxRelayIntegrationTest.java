package com.sourav.payments.paymentapi;

import com.sourav.payments.events.PaymentCreated;
import com.sourav.payments.paymentapi.application.CreatePaymentCommand;
import com.sourav.payments.paymentapi.application.OutboxRelay;
import com.sourav.payments.paymentapi.application.PaymentService;
import com.sourav.payments.paymentapi.application.port.out.EventNotPublishedException;
import com.sourav.payments.paymentapi.application.port.out.EventPublisher;
import com.sourav.payments.paymentapi.application.port.out.OutboxEvent;
import com.sourav.payments.paymentapi.domain.IdempotencyKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.willAnswer;

/** Runs the relay against a real PostgreSQL. Only the sending is replaced, so no Kafka broker is needed. */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class OutboxRelayIntegrationTest {

    @Autowired
    OutboxRelay relay;

    @Autowired
    PaymentService service;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    JsonMapper jsonMapper;

    @MockitoBean
    EventPublisher publisher;

    private final List<OutboxEvent> published = new CopyOnWriteArrayList<>();

    @BeforeEach
    void emptyOutbox() {
        jdbc.update("DELETE FROM payment.outbox_events");
        willAnswer(call -> published.add(call.getArgument(0))).given(publisher).publish(any());
    }

    @Test
    void publishesInOrderAndRespectsTheBatchSize() {
        var first = createPayment();
        var second = createPayment();
        var third = createPayment();

        relay.publishBatch(2);
        assertThat(publishedPayments()).containsExactly(first, second);
        assertThat(unpublishedPayments()).containsExactly(third);

        relay.publishBatch(2);
        assertThat(publishedPayments()).containsExactly(first, second, third);
        assertThat(unpublishedPayments()).isEmpty();
    }

    @Test
    void publishesTheStoredEventAsJson() {
        var payment = createPayment();

        relay.publishBatch(1);

        var event = jsonMapper.readValue(published.getFirst().payload(), PaymentCreated.class);
        assertThat(event.paymentId()).isEqualTo(payment);
        assertThat(event.amount()).isEqualTo(new BigDecimal("10.50"));
    }

    @Test
    void failedEventAndLaterOnesArePublishedInTheNextRun() {
        var first = createPayment();
        var second = createPayment();
        var third = createPayment();
        // The first send works, the second fails, all others work.
        willAnswer(call -> published.add(call.getArgument(0)))
                .willAnswer(call -> {
                    throw new EventNotPublishedException(call.getArgument(0), null);
                })
                .willAnswer(call -> published.add(call.getArgument(0)))
                .given(publisher).publish(any());

        relay.publishBatch(10);
        assertThat(publishedPayments()).containsExactly(first);
        assertThat(unpublishedPayments()).containsExactly(second, third);

        relay.publishBatch(10);
        assertThat(publishedPayments()).containsExactly(first, second, third);
        assertThat(unpublishedPayments()).isEmpty();
    }

    /** Like two application instances: the second relay waits for the first, and does not send the event again. */
    @Test
    void simultaneousRelaysPublishEachEventOnce() throws Exception {
        var payment = createPayment();
        var sending = new CountDownLatch(1);
        var finishSend = new CountDownLatch(1);
        willAnswer(call -> {
            sending.countDown();
            finishSend.await(30, TimeUnit.SECONDS);
            return published.add(call.getArgument(0));
        }).given(publisher).publish(any());

        var firstRelay = CompletableFuture.runAsync(() -> relay.publishBatch(10));
        assertThat(sending.await(10, TimeUnit.SECONDS)).isTrue();
        var secondRelay = CompletableFuture.runAsync(() -> relay.publishBatch(10));
        try {
            assertThatThrownBy(() -> secondRelay.get(500, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
        } finally {
            finishSend.countDown();
        }

        CompletableFuture.allOf(firstRelay, secondRelay).get(10, TimeUnit.SECONDS);
        assertThat(publishedPayments()).containsExactly(payment);
        assertThat(unpublishedPayments()).isEmpty();
    }

    private UUID createPayment() {
        var key = new IdempotencyKey(UUID.randomUUID().toString());
        var command = new CreatePaymentCommand(key, new BigDecimal("10.50"), "EUR", "DE001", "DE002");
        return service.createPayment(command).payment().id().value();
    }

    private List<UUID> publishedPayments() {
        return published.stream().map(OutboxEvent::aggregateId).toList();
    }

    private List<UUID> unpublishedPayments() {
        return jdbc.queryForList(
                "SELECT aggregate_id FROM payment.outbox_events WHERE published_at IS NULL ORDER BY id", UUID.class);
    }
}
