package com.sourav.payments.paymentapi.domain;

import static com.sourav.payments.paymentapi.domain.DomainConstants.FIELD_IDEMPOTENCY_KEY;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_MUST_NOT_BE_BLANK;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_NOT_VISIBLE_ASCII;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_TOO_LONG;

import java.util.regex.Pattern;

/**
 * Chosen by the client to identify one payment request, so a retry can be recognised.
 * The value is kept exactly as sent: it is case-sensitive and never trimmed.
 */
public record IdempotencyKey(String value) {

    public static final int MAX_LENGTH = 255;

    private static final Pattern VISIBLE_ASCII = Pattern.compile("[!-~]+");

    public IdempotencyKey {
        if (value == null || value.isBlank()) {
            throw new InvalidPaymentException(MSG_MUST_NOT_BE_BLANK.formatted(FIELD_IDEMPOTENCY_KEY));
        }
        if (value.length() > MAX_LENGTH) {
            throw new InvalidPaymentException(MSG_TOO_LONG.formatted(FIELD_IDEMPOTENCY_KEY, MAX_LENGTH));
        }
        if (!VISIBLE_ASCII.matcher(value).matches()) {
            throw new InvalidPaymentException(MSG_NOT_VISIBLE_ASCII.formatted(FIELD_IDEMPOTENCY_KEY));
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
