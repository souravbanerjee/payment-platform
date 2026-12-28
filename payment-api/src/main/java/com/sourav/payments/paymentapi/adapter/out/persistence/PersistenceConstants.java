package com.sourav.payments.paymentapi.adapter.out.persistence;

import com.sourav.payments.paymentapi.domain.IdempotencyKey;

/** Table and column names of the payment schema (see db/migration), and the names stored in the outbox. */
final class PersistenceConstants {

    static final String TABLE_PAYMENTS = "payments";
    static final String TABLE_OUTBOX_EVENTS = "outbox_events";
    static final String UQ_IDEMPOTENCY_KEY = "uq_payments_idempotency_key";

    static final String COL_IDEMPOTENCY_KEY = "idempotency_key";
    static final String COL_DEBTOR_ACCOUNT = "debtor_account";
    static final String COL_CREDITOR_ACCOUNT = "creditor_account";
    static final String COL_CREATED_AT = "created_at";
    static final String COL_UPDATED_AT = "updated_at";
    static final String COL_EVENT_ID = "event_id";
    static final String COL_AGGREGATE_TYPE = "aggregate_type";
    static final String COL_AGGREGATE_ID = "aggregate_id";
    static final String COL_EVENT_TYPE = "event_type";
    static final String COL_PUBLISHED_AT = "published_at";

    static final String AGGREGATE_PAYMENT = "Payment";
    static final String EVENT_PAYMENT_CREATED = "PaymentCreated";

    static final int IDEMPOTENCY_KEY_LENGTH = IdempotencyKey.MAX_LENGTH;
    static final int AMOUNT_PRECISION = 19;
    static final int AMOUNT_SCALE = 4;
    static final int CURRENCY_LENGTH = 3;
    static final int ACCOUNT_LENGTH = 34;
    static final int AGGREGATE_TYPE_LENGTH = 50;
    static final int EVENT_TYPE_LENGTH = 100;

    private PersistenceConstants() {
    }
}
