package com.sourav.payments.paymentapi.adapter.out.persistence;

import com.sourav.payments.events.PaymentCreated;
import com.sourav.payments.paymentapi.domain.IdempotencyKey;
import com.sourav.payments.paymentapi.domain.Money;
import com.sourav.payments.paymentapi.domain.Payment;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;

import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.AGGREGATE_PAYMENT;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.EVENT_PAYMENT_CREATED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;

/** Checks the mapping from payment to outbox row. The database itself is not involved. */
class OutboxPersistenceAdapterTest {

    private static final Instant CREATED_AT = Instant.parse("2026-12-22T10:00:00Z");

    private final OutboxEventJpaRepository repository = mock(OutboxEventJpaRepository.class);
    private final JsonMapper jsonMapper = new JsonMapper();
    private final OutboxPersistenceAdapter adapter = new OutboxPersistenceAdapter(repository, jsonMapper);

    @Test
    void storesPaymentCreatedAsJson() {
        var payment = Payment.create(new IdempotencyKey("key-1"), Money.of(new BigDecimal("10.50"), "EUR"),
                "DE001", "DE002", CREATED_AT);

        adapter.addPaymentCreated(payment);

        var saved = ArgumentCaptor.forClass(OutboxEventEntity.class);
        then(repository).should().save(saved.capture());
        var row = saved.getValue();
        assertThat(row.getAggregateType()).isEqualTo(AGGREGATE_PAYMENT);
        assertThat(row.getAggregateId()).isEqualTo(payment.id().value());
        assertThat(row.getEventType()).isEqualTo(EVENT_PAYMENT_CREATED);
        assertThat(row.getCreatedAt()).isEqualTo(CREATED_AT);
        assertThat(jsonMapper.readValue(row.getPayload(), PaymentCreated.class))
                .isEqualTo(new PaymentCreated(row.getEventId(), payment.id().value(), new BigDecimal("10.50"),
                        "EUR", "DE001", "DE002", CREATED_AT));
    }
}
