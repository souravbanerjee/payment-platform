package com.sourav.payments.paymentapi.adapter.out.persistence;

import com.sourav.payments.paymentapi.application.port.out.DuplicateIdempotencyKeyException;
import com.sourav.payments.paymentapi.application.port.out.PaymentRepository;
import com.sourav.payments.paymentapi.domain.IdempotencyKey;
import com.sourav.payments.paymentapi.domain.Money;
import com.sourav.payments.paymentapi.domain.Payment;
import com.sourav.payments.paymentapi.domain.PaymentId;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.UQ_IDEMPOTENCY_KEY;

/** Implements the {@link PaymentRepository} port with Spring Data JPA and maps between entity and domain. */
@Component
class PaymentPersistenceAdapter implements PaymentRepository {

    private final PaymentJpaRepository repository;

    PaymentPersistenceAdapter(PaymentJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void save(Payment payment) {
        var existing = repository.findById(payment.id().value());
        if (existing.isPresent()) {
            // Only the status changes after creation.
            existing.get().updateStatus(payment.status(), payment.updatedAt());
            return;
        }
        insert(payment);
    }

    private void insert(Payment payment) {
        try {
            // Flush now, so a duplicate key fails here and not later at commit.
            repository.saveAndFlush(toEntity(payment));
        } catch (DataIntegrityViolationException e) {
            if (isDuplicateIdempotencyKey(e)) {
                throw new DuplicateIdempotencyKeyException(e);
            }
            throw e;
        }
    }

    private static boolean isDuplicateIdempotencyKey(DataIntegrityViolationException e) {
        return e.getCause() instanceof ConstraintViolationException violation
                && UQ_IDEMPOTENCY_KEY.equals(violation.getConstraintName());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Payment> findById(PaymentId id) {
        return repository.findById(id.value()).map(PaymentPersistenceAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Payment> findByIdempotencyKey(IdempotencyKey key) {
        return repository.findByIdempotencyKey(key.value()).map(PaymentPersistenceAdapter::toDomain);
    }

    private static PaymentEntity toEntity(Payment payment) {
        return new PaymentEntity(
                payment.id().value(),
                payment.idempotencyKey().value(),
                payment.money().amount(),
                payment.money().currency().getCurrencyCode(),
                payment.debtorAccount(),
                payment.creditorAccount(),
                payment.status(),
                payment.createdAt(),
                payment.updatedAt());
    }

    private static Payment toDomain(PaymentEntity entity) {
        return Payment.restore(
                new PaymentId(entity.getId()),
                new IdempotencyKey(entity.getIdempotencyKey()),
                Money.of(entity.getAmount(), entity.getCurrency()),
                entity.getDebtorAccount(),
                entity.getCreditorAccount(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }
}
