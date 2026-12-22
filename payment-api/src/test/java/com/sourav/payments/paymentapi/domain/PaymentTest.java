package com.sourav.payments.paymentapi.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static com.sourav.payments.paymentapi.domain.DomainConstants.*;
import static com.sourav.payments.paymentapi.domain.TestData.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentTest {

    private static final Money TEN_EUR = Money.of(BigDecimal.TEN, EUR);

    @Test
    void newPaymentIsPending() {
        var payment = Payment.create(TEN_EUR, DEBTOR_ACCOUNT, CREDITOR_ACCOUNT, T0);

        assertThat(payment.id()).isNotNull();
        assertThat(payment.status()).isEqualTo(PaymentStatus.PENDING);
        assertThat(payment.createdAt()).isEqualTo(T0);
        assertThat(payment.updatedAt()).isEqualTo(T0);
    }

    @Test
    void rejectsSameDebtorAndCreditor() {
        assertThatThrownBy(() -> Payment.create(TEN_EUR, DEBTOR_ACCOUNT, DEBTOR_ACCOUNT, T0))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessage(MSG_SAME_DEBTOR_AND_CREDITOR);
    }

    @Test
    void rejectsBlankFields() {
        assertThatThrownBy(() -> Payment.create(TEN_EUR, EMPTY, CREDITOR_ACCOUNT, T0))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessage(MSG_MUST_NOT_BE_BLANK.formatted(FIELD_DEBTOR_ACCOUNT));
        assertThatThrownBy(() -> Payment.create(TEN_EUR, DEBTOR_ACCOUNT, BLANK, T0))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessage(MSG_MUST_NOT_BE_BLANK.formatted(FIELD_CREDITOR_ACCOUNT));
    }

    @Test
    void approvedPaymentCanBeCompleted() {
        var payment = Payment.create(TEN_EUR, DEBTOR_ACCOUNT, CREDITOR_ACCOUNT, T0);

        payment.approve(T1);
        assertThat(payment.status()).isEqualTo(PaymentStatus.APPROVED);
        assertThat(payment.updatedAt()).isEqualTo(T1);

        payment.complete(T1);
        assertThat(payment.status()).isEqualTo(PaymentStatus.COMPLETED);
    }

    @Test
    void pendingPaymentCannotBeCompleted() {
        var payment = Payment.create(TEN_EUR, DEBTOR_ACCOUNT, CREDITOR_ACCOUNT, T0);

        assertThatThrownBy(() -> payment.complete(T1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage(MSG_ILLEGAL_STATUS_TRANSITION.formatted(
                        payment.id(), PaymentStatus.PENDING, PaymentStatus.COMPLETED));
    }

    @Test
    void rejectedPaymentIsFinal() {
        var payment = Payment.create(TEN_EUR, DEBTOR_ACCOUNT, CREDITOR_ACCOUNT, T0);
        payment.reject(T1);

        assertThatThrownBy(() -> payment.approve(T1)).isInstanceOf(IllegalStateException.class);
        assertThat(payment.status()).isEqualTo(PaymentStatus.REJECTED);
    }
}
