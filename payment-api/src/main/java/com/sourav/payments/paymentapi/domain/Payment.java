package com.sourav.payments.paymentapi.domain;

import static com.sourav.payments.paymentapi.domain.DomainConstants.FIELD_CREATED_AT;
import static com.sourav.payments.paymentapi.domain.DomainConstants.FIELD_CREDITOR_ACCOUNT;
import static com.sourav.payments.paymentapi.domain.DomainConstants.FIELD_DEBTOR_ACCOUNT;
import static com.sourav.payments.paymentapi.domain.DomainConstants.FIELD_ID;
import static com.sourav.payments.paymentapi.domain.DomainConstants.FIELD_IDEMPOTENCY_KEY;
import static com.sourav.payments.paymentapi.domain.DomainConstants.FIELD_MONEY;
import static com.sourav.payments.paymentapi.domain.DomainConstants.FIELD_NOW;
import static com.sourav.payments.paymentapi.domain.DomainConstants.FIELD_STATUS;
import static com.sourav.payments.paymentapi.domain.DomainConstants.FIELD_UPDATED_AT;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_ILLEGAL_STATUS_TRANSITION;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_MUST_NOT_BE_BLANK;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_SAME_DEBTOR_AND_CREDITOR;

import java.time.Instant;
import java.util.Objects;

/** Payment aggregate root. All state changes go through its methods so the lifecycle rules hold. */
public final class Payment {

    private final PaymentId id;
    private final IdempotencyKey idempotencyKey;
    private final Money money;
    private final String debtorAccount;
    private final String creditorAccount;
    private final Instant createdAt;
    private PaymentStatus status;
    private Instant updatedAt;

    private Payment(PaymentId id, IdempotencyKey idempotencyKey, Money money, String debtorAccount,
                    String creditorAccount, PaymentStatus status, Instant createdAt, Instant updatedAt) {
        this.id = Objects.requireNonNull(id, FIELD_ID);
        this.idempotencyKey = Objects.requireNonNull(idempotencyKey, FIELD_IDEMPOTENCY_KEY);
        this.money = Objects.requireNonNull(money, FIELD_MONEY);
        this.debtorAccount = requireText(debtorAccount, FIELD_DEBTOR_ACCOUNT);
        this.creditorAccount = requireText(creditorAccount, FIELD_CREDITOR_ACCOUNT);
        this.status = Objects.requireNonNull(status, FIELD_STATUS);
        this.createdAt = Objects.requireNonNull(createdAt, FIELD_CREATED_AT);
        this.updatedAt = Objects.requireNonNull(updatedAt, FIELD_UPDATED_AT);
        if (debtorAccount.equals(creditorAccount)) {
            throw new InvalidPaymentException(MSG_SAME_DEBTOR_AND_CREDITOR);
        }
    }

    /** Creates a new payment in {@link PaymentStatus#PENDING}. */
    public static Payment create(IdempotencyKey idempotencyKey, Money money, String debtorAccount,
                                 String creditorAccount, Instant now) {
        return new Payment(PaymentId.newId(), idempotencyKey, money, debtorAccount, creditorAccount,
                PaymentStatus.PENDING, now, now);
    }

    /** Rebuilds a payment from storage; does not apply creation rules such as the initial status. */
    public static Payment restore(PaymentId id, IdempotencyKey idempotencyKey, Money money,
                                  String debtorAccount, String creditorAccount, PaymentStatus status,
                                  Instant createdAt, Instant updatedAt) {
        return new Payment(id, idempotencyKey, money, debtorAccount, creditorAccount,
                status, createdAt, updatedAt);
    }

    /** True if amount, currency, debtor and creditor are equal. Id, key, status and timestamps are ignored. */
    public boolean hasSameDetailsAs(Payment other) {
        return money.equals(other.money)
                && debtorAccount.equals(other.debtorAccount)
                && creditorAccount.equals(other.creditorAccount);
    }

    public void approve(Instant now) {
        transitionTo(PaymentStatus.APPROVED, now);
    }

    public void reject(Instant now) {
        transitionTo(PaymentStatus.REJECTED, now);
    }

    public void complete(Instant now) {
        transitionTo(PaymentStatus.COMPLETED, now);
    }

    private void transitionTo(PaymentStatus next, Instant now) {
        if (!status.canTransitionTo(next)) {
            throw new IllegalStateException(MSG_ILLEGAL_STATUS_TRANSITION.formatted(id, status, next));
        }
        status = next;
        updatedAt = Objects.requireNonNull(now, FIELD_NOW);
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new InvalidPaymentException(MSG_MUST_NOT_BE_BLANK.formatted(name));
        }
        return value;
    }

    public PaymentId id() {
        return id;
    }

    public IdempotencyKey idempotencyKey() {
        return idempotencyKey;
    }

    public Money money() {
        return money;
    }

    public String debtorAccount() {
        return debtorAccount;
    }

    public String creditorAccount() {
        return creditorAccount;
    }

    public PaymentStatus status() {
        return status;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
