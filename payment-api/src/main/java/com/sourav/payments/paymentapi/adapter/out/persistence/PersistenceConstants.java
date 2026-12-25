package com.sourav.payments.paymentapi.adapter.out.persistence;

import com.sourav.payments.paymentapi.domain.IdempotencyKey;

/** Table and column names of the payment schema (see db/migration). */
final class PersistenceConstants {

    static final String TABLE_PAYMENTS = "payments";
    static final String UQ_IDEMPOTENCY_KEY = "uq_payments_idempotency_key";

    static final String COL_IDEMPOTENCY_KEY = "idempotency_key";
    static final String COL_DEBTOR_ACCOUNT = "debtor_account";
    static final String COL_CREDITOR_ACCOUNT = "creditor_account";
    static final String COL_CREATED_AT = "created_at";
    static final String COL_UPDATED_AT = "updated_at";

    static final int IDEMPOTENCY_KEY_LENGTH = IdempotencyKey.MAX_LENGTH;
    static final int AMOUNT_PRECISION = 19;
    static final int AMOUNT_SCALE = 4;
    static final int CURRENCY_LENGTH = 3;
    static final int ACCOUNT_LENGTH = 34;

    private PersistenceConstants() {
    }
}
