package com.sourav.payments.paymentapi.domain;

/**
 * Field names and error message templates used by the payment domain.
 * Templates are filled with {@link String#formatted(Object...)}.
 */
public final class DomainConstants {

    // Field names (used in null checks and validation messages)
    public static final String FIELD_ID = "id";
    public static final String FIELD_VALUE = "value";
    public static final String FIELD_MONEY = "money";
    public static final String FIELD_AMOUNT = "amount";
    public static final String FIELD_CURRENCY = "currency";
    public static final String FIELD_CURRENCY_CODE = "currencyCode";
    public static final String FIELD_STATUS = "status";
    public static final String FIELD_CREATED_AT = "createdAt";
    public static final String FIELD_UPDATED_AT = "updatedAt";
    public static final String FIELD_NOW = "now";
    public static final String FIELD_DEBTOR_ACCOUNT = "Debtor account";
    public static final String FIELD_CREDITOR_ACCOUNT = "Creditor account";
    public static final String FIELD_IDEMPOTENCY_KEY = "Idempotency key";

    // Error messages
    public static final String MSG_AMOUNT_NOT_POSITIVE = "Amount must be positive";
    public static final String MSG_CURRENCY_NOT_SUPPORTED = "Currency %s has no minor units and is not supported";
    public static final String MSG_TOO_MANY_DECIMALS = "Amount %s has more than %d decimals for %s";
    public static final String MSG_UNKNOWN_CURRENCY = "Unknown currency %s";
    public static final String MSG_MUST_NOT_BE_BLANK = "%s must not be blank";
    public static final String MSG_TOO_LONG = "%s must not be longer than %d characters";
    public static final String MSG_NOT_VISIBLE_ASCII = "%s must contain only visible ASCII characters without spaces";
    public static final String MSG_SAME_DEBTOR_AND_CREDITOR = "Debtor and creditor account must differ";
    public static final String MSG_ILLEGAL_STATUS_TRANSITION = "Payment %s cannot go from %s to %s";

    private DomainConstants() {
    }
}
