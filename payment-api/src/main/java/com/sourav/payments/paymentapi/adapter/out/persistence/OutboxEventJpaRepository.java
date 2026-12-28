package com.sourav.payments.paymentapi.adapter.out.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;

interface OutboxEventJpaRepository extends JpaRepository<OutboxEventEntity, Long> {

    /**
     * Selects by published_at, never by "last id read": ids are assigned at insert, not at commit, so a
     * lower id can become visible later. Does not use SKIP LOCKED: a second relay would skip an event
     * that is being sent, and could publish a later event of the same payment first.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<OutboxEventEntity> findByPublishedAtIsNullOrderById(Limit limit);
}
