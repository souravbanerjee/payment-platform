package com.sourav.payments.paymentapi.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.sourav.payments.paymentapi.domain.DomainConstants.FIELD_IDEMPOTENCY_KEY;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_MUST_NOT_BE_BLANK;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_NOT_VISIBLE_ASCII;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_TOO_LONG;
import static com.sourav.payments.paymentapi.domain.TestData.BLANK;
import static com.sourav.payments.paymentapi.domain.TestData.EMPTY;
import static com.sourav.payments.paymentapi.domain.TestData.KEY_FIRST_AND_LAST_VISIBLE_ASCII;
import static com.sourav.payments.paymentapi.domain.TestData.KEY_NOT_ASCII;
import static com.sourav.payments.paymentapi.domain.TestData.KEY_UUID;
import static com.sourav.payments.paymentapi.domain.TestData.KEY_WITH_NEWLINE;
import static com.sourav.payments.paymentapi.domain.TestData.KEY_WITH_SPACE;
import static com.sourav.payments.paymentapi.domain.TestData.KEY_WITH_TRAILING_SPACE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IdempotencyKeyTest {

    @ParameterizedTest
    @ValueSource(strings = {KEY_UUID, KEY_FIRST_AND_LAST_VISIBLE_ASCII})
    void keepsValidValueUnchanged(String value) {
        var key = new IdempotencyKey(value);

        assertThat(key.value()).isEqualTo(value);
        assertThat(key).hasToString(value);
    }

    @Test
    void sameValueIsEqual() {
        assertThat(new IdempotencyKey(KEY_UUID)).isEqualTo(new IdempotencyKey(KEY_UUID));
    }

    @Test
    void isCaseSensitive() {
        assertThat(new IdempotencyKey(KEY_UUID)).isNotEqualTo(new IdempotencyKey(KEY_UUID.toUpperCase()));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {EMPTY, BLANK})
    void rejectsMissingOrBlankValue(String value) {
        assertThatThrownBy(() -> new IdempotencyKey(value))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessage(MSG_MUST_NOT_BE_BLANK.formatted(FIELD_IDEMPOTENCY_KEY));
    }

    @Test
    void acceptsMaxLengthAndRejectsOneMore() {
        var longest = "a".repeat(IdempotencyKey.MAX_LENGTH);

        assertThat(new IdempotencyKey(longest).value()).isEqualTo(longest);
        assertThatThrownBy(() -> new IdempotencyKey(longest + "a"))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessage(MSG_TOO_LONG.formatted(FIELD_IDEMPOTENCY_KEY, IdempotencyKey.MAX_LENGTH));
    }

    @ParameterizedTest
    @ValueSource(strings = {KEY_WITH_SPACE, KEY_WITH_TRAILING_SPACE, KEY_WITH_NEWLINE, KEY_NOT_ASCII})
    void rejectsSpacesControlCharactersAndNonAscii(String value) {
        assertThatThrownBy(() -> new IdempotencyKey(value))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessage(MSG_NOT_VISIBLE_ASCII.formatted(FIELD_IDEMPOTENCY_KEY));
    }
}
