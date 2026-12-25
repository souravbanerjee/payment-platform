package com.sourav.payments.paymentapi.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_AMOUNT_NOT_POSITIVE;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_CURRENCY_NOT_SUPPORTED;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_TOO_MANY_DECIMALS;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_UNKNOWN_CURRENCY;
import static com.sourav.payments.paymentapi.domain.TestData.AMOUNT_100;
import static com.sourav.payments.paymentapi.domain.TestData.AMOUNT_100_0000;
import static com.sourav.payments.paymentapi.domain.TestData.AMOUNT_10_5;
import static com.sourav.payments.paymentapi.domain.TestData.AMOUNT_10_50;
import static com.sourav.payments.paymentapi.domain.TestData.AMOUNT_10_5000;
import static com.sourav.payments.paymentapi.domain.TestData.AMOUNT_TOO_PRECISE_EUR;
import static com.sourav.payments.paymentapi.domain.TestData.AMOUNT_TOO_PRECISE_JPY;
import static com.sourav.payments.paymentapi.domain.TestData.EUR;
import static com.sourav.payments.paymentapi.domain.TestData.EUR_DECIMALS;
import static com.sourav.payments.paymentapi.domain.TestData.JPY;
import static com.sourav.payments.paymentapi.domain.TestData.MINUS_ONE;
import static com.sourav.payments.paymentapi.domain.TestData.MINUS_ONE_CENT;
import static com.sourav.payments.paymentapi.domain.TestData.NON_MONETARY_CURRENCY;
import static com.sourav.payments.paymentapi.domain.TestData.UNKNOWN_CURRENCY;
import static com.sourav.payments.paymentapi.domain.TestData.ZERO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    void normalisesAmountToCurrencyMinorUnits() {
        assertThat(Money.of(new BigDecimal(AMOUNT_10_5), EUR).amount()).isEqualTo(new BigDecimal(AMOUNT_10_50));
        assertThat(Money.of(new BigDecimal(AMOUNT_100_0000), JPY).amount()).isEqualTo(new BigDecimal(AMOUNT_100));
    }

    @Test
    void sameValueWithDifferentScaleIsEqual() {
        assertThat(Money.of(new BigDecimal(AMOUNT_10_5), EUR)).isEqualTo(Money.of(new BigDecimal(AMOUNT_10_5000), EUR));
    }

    @ParameterizedTest
    @ValueSource(strings = {ZERO, MINUS_ONE, MINUS_ONE_CENT})
    void rejectsNonPositiveAmounts(String amount) {
        assertThatThrownBy(() -> Money.of(new BigDecimal(amount), EUR))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessage(MSG_AMOUNT_NOT_POSITIVE);
    }

    @Test
    void rejectsMoreDecimalsThanTheCurrencyAllows() {
        assertThatThrownBy(() -> Money.of(new BigDecimal(AMOUNT_TOO_PRECISE_EUR), EUR))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessage(MSG_TOO_MANY_DECIMALS.formatted(AMOUNT_TOO_PRECISE_EUR, EUR_DECIMALS, EUR));
        assertThatThrownBy(() -> Money.of(new BigDecimal(AMOUNT_TOO_PRECISE_JPY), JPY))
                .isInstanceOf(InvalidPaymentException.class);
    }

    @Test
    void rejectsUnknownAndNonMonetaryCurrencies() {
        assertThatThrownBy(() -> Money.of(BigDecimal.TEN, UNKNOWN_CURRENCY))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessage(MSG_UNKNOWN_CURRENCY.formatted(UNKNOWN_CURRENCY));
        assertThatThrownBy(() -> Money.of(BigDecimal.TEN, NON_MONETARY_CURRENCY))
                .isInstanceOf(InvalidPaymentException.class)
                .hasMessage(MSG_CURRENCY_NOT_SUPPORTED.formatted(NON_MONETARY_CURRENCY));
    }
}
