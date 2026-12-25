package com.sourav.payments.paymentapi.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static com.sourav.payments.paymentapi.domain.DomainConstants.FIELD_CREDITOR_ACCOUNT;
import static com.sourav.payments.paymentapi.domain.DomainConstants.FIELD_DEBTOR_ACCOUNT;
import static com.sourav.payments.paymentapi.domain.DomainConstants.FIELD_IDEMPOTENCY_KEY;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_ILLEGAL_STATUS_TRANSITION;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_MUST_NOT_BE_BLANK;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_SAME_DEBTOR_AND_CREDITOR;
import static com.sourav.payments.paymentapi.domain.TestData.AMOUNT_10_5;
import static com.sourav.payments.paymentapi.domain.TestData.AMOUNT_10_5000;
import static com.sourav.payments.paymentapi.domain.TestData.BLANK;
import static com.sourav.payments.paymentapi.domain.TestData.CREDITOR_ACCOUNT;
import static com.sourav.payments.paymentapi.domain.TestData.DEBTOR_ACCOUNT;
import static com.sourav.payments.paymentapi.domain.TestData.EMPTY;
import static com.sourav.payments.paymentapi.domain.TestData.EUR;
import static com.sourav.payments.paymentapi.domain.TestData.JPY;
import static com.sourav.payments.paymentapi.domain.TestData.KEY_UUID;
import static com.sourav.payments.paymentapi.domain.TestData.OTHER_ACCOUNT;
import static com.sourav.payments.paymentapi.domain.TestData.T0;
import static com.sourav.payments.paymentapi.domain.TestData.T1;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentTest {

    private static final IdempotencyKey KEY = new IdempotencyKey(KEY_UUID);
    private static final Money TEN_EUR = Money.of(BigDecimal.TEN, EUR);

    @Test
    void newPaymentIsPending() {
        var payment = Payment.create(KEY, TEN_EUR, DEBTOR_ACCOUNT, CREDITOR_ACCOUNT, T0);

        assertThat(payment.id()).isNotNull();
        assertThat(payment.idempotencyKey()).isEqualTo(KEY);
        assertThat(payment.status()).isEqualTo(PaymentStatus.PENDING);
        assertThat(payment.createdAt()).isEqualTo(T0);
        assertThat(payment.updatedAt()).isEqualTo(T0);
    }

    @Test
    void rejectsSameDebtorAndCreditor() {
        assertThatThrownBy(() -> Payment.create(KEY, TEN_EUR, DEBTOR_ACCOUNT, DEBTOR_ACCOUNT, T0))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessage(MSG_SAME_DEBTOR_AND_CREDITOR);
    }

    @Test
    void rejectsBlankFields() {
        assertThatThrownBy(() -> Payment.create(KEY, TEN_EUR, EMPTY, CREDITOR_ACCOUNT, T0))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessage(MSG_MUST_NOT_BE_BLANK.formatted(FIELD_DEBTOR_ACCOUNT));
        assertThatThrownBy(() -> Payment.create(KEY, TEN_EUR, DEBTOR_ACCOUNT, BLANK, T0))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessage(MSG_MUST_NOT_BE_BLANK.formatted(FIELD_CREDITOR_ACCOUNT));
    }

    @Test
    void requiresIdempotencyKey() {
        assertThatThrownBy(() -> Payment.create(null, TEN_EUR, DEBTOR_ACCOUNT, CREDITOR_ACCOUNT, T0))
                .isInstanceOf(NullPointerException.class)
                .hasMessage(FIELD_IDEMPOTENCY_KEY);
    }

    @Test
    void sameDetailsIgnoreAmountScaleStatusAndTime() {
        var payment = Payment.create(KEY, Money.of(new BigDecimal(AMOUNT_10_5), EUR),
                DEBTOR_ACCOUNT, CREDITOR_ACCOUNT, T0);
        var repeated = Payment.create(KEY, Money.of(new BigDecimal(AMOUNT_10_5000), EUR),
                DEBTOR_ACCOUNT, CREDITOR_ACCOUNT, T1);
        payment.approve(T1);

        assertThat(payment.hasSameDetailsAs(repeated)).isTrue();
    }

    @Test
    void anyDifferentDetailIsDetected() {
        var payment = Payment.create(KEY, TEN_EUR, DEBTOR_ACCOUNT, CREDITOR_ACCOUNT, T0);
        var otherAmount = Money.of(BigDecimal.ONE, EUR);
        var otherCurrency = Money.of(BigDecimal.TEN, JPY);

        assertThat(List.of(
                Payment.create(KEY, otherAmount, DEBTOR_ACCOUNT, CREDITOR_ACCOUNT, T0),
                Payment.create(KEY, otherCurrency, DEBTOR_ACCOUNT, CREDITOR_ACCOUNT, T0),
                Payment.create(KEY, TEN_EUR, OTHER_ACCOUNT, CREDITOR_ACCOUNT, T0),
                Payment.create(KEY, TEN_EUR, DEBTOR_ACCOUNT, OTHER_ACCOUNT, T0)))
                .noneMatch(payment::hasSameDetailsAs);
    }

    @Test
    void approvedPaymentCanBeCompleted() {
        var payment = Payment.create(KEY, TEN_EUR, DEBTOR_ACCOUNT, CREDITOR_ACCOUNT, T0);

        payment.approve(T1);
        assertThat(payment.status()).isEqualTo(PaymentStatus.APPROVED);
        assertThat(payment.updatedAt()).isEqualTo(T1);

        payment.complete(T1);
        assertThat(payment.status()).isEqualTo(PaymentStatus.COMPLETED);
    }

    @Test
    void pendingPaymentCannotBeCompleted() {
        var payment = Payment.create(KEY, TEN_EUR, DEBTOR_ACCOUNT, CREDITOR_ACCOUNT, T0);

        assertThatThrownBy(() -> payment.complete(T1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage(MSG_ILLEGAL_STATUS_TRANSITION.formatted(
                        payment.id(), PaymentStatus.PENDING, PaymentStatus.COMPLETED));
    }

    @Test
    void rejectedPaymentIsFinal() {
        var payment = Payment.create(KEY, TEN_EUR, DEBTOR_ACCOUNT, CREDITOR_ACCOUNT, T0);
        payment.reject(T1);

        assertThatThrownBy(() -> payment.approve(T1)).isInstanceOf(IllegalStateException.class);
        assertThat(payment.status()).isEqualTo(PaymentStatus.REJECTED);
    }
}
