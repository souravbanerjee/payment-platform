package com.sourav.payments.paymentapi.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface OutboxEventJpaRepository extends JpaRepository<OutboxEventEntity, Long> {
}
