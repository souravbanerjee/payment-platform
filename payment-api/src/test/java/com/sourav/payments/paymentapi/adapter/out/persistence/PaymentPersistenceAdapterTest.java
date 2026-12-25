package com.sourav.payments.paymentapi.adapter.out.persistence;

import com.sourav.payments.paymentapi.application.port.out.DuplicateIdempotencyKeyException;
import com.sourav.payments.paymentapi.domain.IdempotencyKey;
import com.sourav.payments.paymentapi.domain.Money;
import com.sourav.payments.paymentapi.domain.Payment;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;

import static com.sourav.payments.paymentapi.adapter.out.persistence.PersistenceConstants.UQ_IDEMPOTENCY_KEY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;

/** Checks the mapping between domain and entity. The database itself is not involved. */
class PaymentPersistenceAdapterTest {

    private static final Payment PAYMENT = Payment.create(
            new IdempotencyKey("key-1"), Money.of(BigDecimal.TEN, "EUR"), "DE001", "DE002",
            Instant.parse("2026-12-22T10:00:00Z"));

    private final PaymentJpaRepository repository = mock(PaymentJpaRepository.class);
    private final PaymentPersistenceAdapter adapter = new PaymentPersistenceAdapter(repository);

    @Test
    void savedPaymentIsLoadedWithAllFields() {
        adapter.save(PAYMENT);
        var saved = ArgumentCaptor.forClass(PaymentEntity.class);
        then(repository).should().saveAndFlush(saved.capture());
        given(repository.findById(PAYMENT.id().value())).willReturn(Optional.of(saved.getValue()));
        given(repository.findByIdempotencyKey(PAYMENT.idempotencyKey().value()))
                .willReturn(Optional.of(saved.getValue()));

        assertThat(adapter.findById(PAYMENT.id())).get()
                .usingRecursiveComparison().isEqualTo(PAYMENT);
        assertThat(adapter.findByIdempotencyKey(PAYMENT.idempotencyKey())).get()
                .usingRecursiveComparison().isEqualTo(PAYMENT);
    }

    @Test
    void duplicateIdempotencyKeyIsTranslated() {
        given(repository.saveAndFlush(any())).willThrow(violationOf(UQ_IDEMPOTENCY_KEY));

        assertThatThrownBy(() -> adapter.save(PAYMENT)).isInstanceOf(DuplicateIdempotencyKeyException.class);
    }

    @Test
    void otherConstraintViolationsAreNotTranslated() {
        var violation = violationOf("ck_payments_amount_positive");
        given(repository.saveAndFlush(any())).willThrow(violation);

        assertThatThrownBy(() -> adapter.save(PAYMENT)).isSameAs(violation);
    }

    private static DataIntegrityViolationException violationOf(String constraint) {
        return new DataIntegrityViolationException("insert failed",
                new ConstraintViolationException("insert failed", new SQLException(), constraint));
    }
}
