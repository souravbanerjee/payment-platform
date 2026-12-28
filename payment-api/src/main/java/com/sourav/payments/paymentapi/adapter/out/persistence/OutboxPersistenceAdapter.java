package com.sourav.payments.paymentapi.adapter.out.persistence;

import com.sourav.payments.events.PaymentCreated;
import com.sourav.payments.paymentapi.application.port.out.OutboxEvent;
import com.sourav.payments.paymentapi.application.port.out.PaymentOutbox;
import com.sourav.payments.paymentapi.domain.Payment;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.AGGREGATE_PAYMENT;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.EVENT_PAYMENT_CREATED;

/** Implements the {@link PaymentOutbox} port: stores events as JSON rows in the outbox table. */
@Component
class OutboxPersistenceAdapter implements PaymentOutbox {

    private final OutboxEventJpaRepository repository;
    private final JsonMapper jsonMapper;

    OutboxPersistenceAdapter(OutboxEventJpaRepository repository, JsonMapper jsonMapper) {
        this.repository = repository;
        this.jsonMapper = jsonMapper;
    }

    /** MANDATORY: fails without a transaction, because the event must be stored together with the payment. */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void addPaymentCreated(Payment payment) {
        var event = toEvent(payment);
        repository.save(new OutboxEventEntity(event.eventId(), AGGREGATE_PAYMENT, event.paymentId(),
                EVENT_PAYMENT_CREATED, jsonMapper.writeValueAsString(event), event.occurredAt()));
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public List<OutboxEvent> lockUnpublished(int limit) {
        return repository.findByPublishedAtIsNullOrderById(Limit.of(limit)).stream()
                .map(row -> new OutboxEvent(row.getId(), row.getAggregateId(), row.getPayload()))
                .toList();
    }

    /** Hibernate writes the change when the transaction commits. */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void markPublished(OutboxEvent event, Instant publishedAt) {
        repository.getReferenceById(event.id()).markPublished(publishedAt);
    }

    private static PaymentCreated toEvent(Payment payment) {
        return new PaymentCreated(
                UUID.randomUUID(),
                payment.id().value(),
                payment.money().amount(),
                payment.money().currency().getCurrencyCode(),
                payment.debtorAccount(),
                payment.creditorAccount(),
                payment.createdAt());
    }
}
