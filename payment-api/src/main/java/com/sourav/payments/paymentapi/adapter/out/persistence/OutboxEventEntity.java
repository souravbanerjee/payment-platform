package com.sourav.payments.paymentapi.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.AGGREGATE_TYPE_LENGTH;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.COL_AGGREGATE_ID;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.COL_AGGREGATE_TYPE;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.COL_CREATED_AT;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.COL_EVENT_ID;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.COL_EVENT_TYPE;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.COL_PUBLISHED_AT;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.EVENT_TYPE_LENGTH;
import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.TABLE_OUTBOX_EVENTS;

/** One event in the outbox. It is waiting to be published as long as {@code publishedAt} is null. */
@Entity
@Table(name = TABLE_OUTBOX_EVENTS)
@Getter(AccessLevel.PACKAGE)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class OutboxEventEntity {

    // Assigned by the database, so rows can be read in the order they were inserted.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = COL_EVENT_ID, nullable = false, updatable = false)
    private UUID eventId;

    @Column(name = COL_AGGREGATE_TYPE, nullable = false, updatable = false, length = AGGREGATE_TYPE_LENGTH)
    private String aggregateType;

    @Column(name = COL_AGGREGATE_ID, nullable = false, updatable = false)
    private UUID aggregateId;

    @Column(name = COL_EVENT_TYPE, nullable = false, updatable = false, length = EVENT_TYPE_LENGTH)
    private String eventType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false)
    private String payload;

    @Column(name = COL_CREATED_AT, nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = COL_PUBLISHED_AT)
    private Instant publishedAt;

    OutboxEventEntity(UUID eventId, String aggregateType, UUID aggregateId, String eventType,
                      String payload, Instant createdAt) {
        this.eventId = eventId;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.payload = payload;
        this.createdAt = createdAt;
    }

    void markPublished(Instant publishedAt) {
        this.publishedAt = publishedAt;
    }
}
