package com.sourav.payments.paymentapi.application;

import com.sourav.payments.paymentapi.application.port.out.DuplicateIdempotencyKeyException;
import com.sourav.payments.paymentapi.application.port.out.PaymentOutbox;
import com.sourav.payments.paymentapi.application.port.out.PaymentRepository;
import com.sourav.payments.paymentapi.domain.IdempotencyKey;
import com.sourav.payments.paymentapi.domain.InvalidPaymentException;
import com.sourav.payments.paymentapi.domain.Money;
import com.sourav.payments.paymentapi.domain.Payment;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionOperations;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

class PaymentServiceTest {

    private static final IdempotencyKey KEY = new IdempotencyKey("key-1");
    private static final CreatePaymentCommand COMMAND =
            new CreatePaymentCommand(KEY, BigDecimal.TEN, "EUR", "DE001", "DE002");

    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final PaymentOutbox outbox = mock(PaymentOutbox.class);
    // Runs the callback directly; real transactions are covered by the outbox integration tests.
    private final PaymentService service =
            new PaymentService(payments, outbox, TransactionOperations.withoutTransaction());

    @Test
    void savesPaymentWithIdempotencyKeyFromCommand() {
        var result = service.createPayment(COMMAND);

        assertThat(result.created()).isTrue();
        assertThat(result.payment().idempotencyKey()).isEqualTo(KEY);
        then(payments).should().save(result.payment());
        then(outbox).should().addPaymentCreated(result.payment());
    }

    @Test
    void repeatedRequestReturnsOriginalPaymentAndSavesNothing() {
        var original = Payment.create(KEY, Money.of(BigDecimal.TEN, "EUR"), "DE001", "DE002",
                Instant.parse("2026-12-22T10:00:00Z"));
        given(payments.findByIdempotencyKey(KEY)).willReturn(Optional.of(original));

        var result = service.createPayment(COMMAND);

        assertThat(result.created()).isFalse();
        assertThat(result.payment()).isSameAs(original);
        then(payments).should(never()).save(any());
        then(outbox).shouldHaveNoInteractions();
    }

    @Test
    void sameKeyWithDifferentDetailsIsRejectedAndSavesNothing() {
        var original = Payment.create(KEY, Money.of(BigDecimal.ONE, "EUR"), "DE001", "DE002",
                Instant.parse("2026-12-22T10:00:00Z"));
        given(payments.findByIdempotencyKey(KEY)).willReturn(Optional.of(original));

        assertThatThrownBy(() -> service.createPayment(COMMAND))
                .isInstanceOf(IdempotencyKeyReusedException.class);
        then(payments).should(never()).save(any());
        then(outbox).shouldHaveNoInteractions();
    }

    @Test
    void lostRaceWithSameDetailsReturnsTheStoredPayment() {
        var original = storedDuringSave(BigDecimal.TEN);

        var result = service.createPayment(COMMAND);

        assertThat(result.created()).isFalse();
        assertThat(result.payment()).isSameAs(original);
        then(outbox).shouldHaveNoInteractions();
    }

    @Test
    void lostRaceWithDifferentDetailsIsRejected() {
        storedDuringSave(BigDecimal.ONE);

        assertThatThrownBy(() -> service.createPayment(COMMAND))
                .isInstanceOf(IdempotencyKeyReusedException.class);
    }

    /** The first lookup finds nothing, the insert hits a duplicate key, the second lookup finds the payment. */
    private Payment storedDuringSave(BigDecimal amount) {
        var original = Payment.create(KEY, Money.of(amount, "EUR"), "DE001", "DE002",
                Instant.parse("2026-12-22T10:00:00Z"));
        given(payments.findByIdempotencyKey(KEY)).willReturn(Optional.empty(), Optional.of(original));
        willThrow(new DuplicateIdempotencyKeyException(null)).given(payments).save(any());
        return original;
    }

    @Test
    void invalidRequestIsRejectedBeforeLookingUpTheKey() {
        var invalid = new CreatePaymentCommand(KEY, BigDecimal.TEN, "EUR", "DE001", "DE001");

        assertThatThrownBy(() -> service.createPayment(invalid)).isInstanceOf(InvalidPaymentException.class);
        then(payments).shouldHaveNoInteractions();
    }
}
