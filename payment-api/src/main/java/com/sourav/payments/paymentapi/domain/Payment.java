package com.sourav.payments.paymentapi.domain;

import static com.sourav.payments.paymentapi.domain.DomainConstants.*;

import java.time.Instant;
import java.util.Objects;

/** Payment aggregate root. All state changes go through its methods so the lifecycle rules hold. */
public final class Payment {

    private final PaymentId id;
    private final Money money;
    private final String debtorAccount;
    private final String creditorAccount;
    private final Instant createdAt;
    private PaymentStatus status;
    private Instant updatedAt;

    private Payment(PaymentId id, Money money, String debtorAccount,
                    String creditorAccount, PaymentStatus status, Instant createdAt, Instant updatedAt) {
        this.id = Objects.requireNonNull(id, FIELD_ID);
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
    public static Payment create(Money money, String debtorAccount, String creditorAccount, Instant now) {
        return new Payment(PaymentId.newId(), money, debtorAccount, creditorAccount,
                PaymentStatus.PENDING, now, now);
    }

    /** Rebuilds a payment from storage; does not apply creation rules such as the initial status. */
    public static Payment restore(PaymentId id, Money money, String debtorAccount, String creditorAccount,
                                  PaymentStatus status, Instant createdAt, Instant updatedAt) {
        return new Payment(id, money, debtorAccount, creditorAccount, status, createdAt, updatedAt);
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
