package com.sourav.payments.paymentapi.domain;

import java.util.Set;

/**
 * Payment lifecycle: {@code PENDING -> APPROVED | REJECTED}, then {@code APPROVED -> COMPLETED}
 * once the ledger has booked it.
 */
public enum PaymentStatus {
    PENDING,
    APPROVED,
    REJECTED,
    COMPLETED;

    boolean canTransitionTo(PaymentStatus next) {
        return switch (this) {
            case PENDING -> Set.of(APPROVED, REJECTED).contains(next);
            case APPROVED -> next == COMPLETED;
            case REJECTED, COMPLETED -> false;
        };
    }
}
