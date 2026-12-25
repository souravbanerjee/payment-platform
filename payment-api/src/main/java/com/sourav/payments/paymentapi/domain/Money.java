package com.sourav.payments.paymentapi.domain;

import static com.sourav.payments.paymentapi.domain.DomainConstants.FIELD_AMOUNT;
import static com.sourav.payments.paymentapi.domain.DomainConstants.FIELD_CURRENCY;
import static com.sourav.payments.paymentapi.domain.DomainConstants.FIELD_CURRENCY_CODE;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_AMOUNT_NOT_POSITIVE;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_CURRENCY_NOT_SUPPORTED;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_TOO_MANY_DECIMALS;
import static com.sourav.payments.paymentapi.domain.DomainConstants.MSG_UNKNOWN_CURRENCY;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

/**
 * A positive amount in an ISO 4217 currency. The amount is normalised to the
 * currency's minor units, so {@code 10.5 EUR} and {@code 10.50 EUR} are equal.
 */
public record Money(BigDecimal amount, Currency currency) {

    public Money {
        Objects.requireNonNull(amount, FIELD_AMOUNT);
        Objects.requireNonNull(currency, FIELD_CURRENCY);
        if (amount.signum() <= 0) {
            throw new InvalidPaymentException(MSG_AMOUNT_NOT_POSITIVE);
        }
        int minorUnits = currency.getDefaultFractionDigits();
        if (minorUnits < 0) {
            throw new InvalidPaymentException(MSG_CURRENCY_NOT_SUPPORTED.formatted(currency));
        }
        if (amount.stripTrailingZeros().scale() > minorUnits) {
            throw new InvalidPaymentException(
                    MSG_TOO_MANY_DECIMALS.formatted(amount.toPlainString(), minorUnits, currency));
        }
        amount = amount.setScale(minorUnits);
    }

    public static Money of(BigDecimal amount, String currencyCode) {
        Objects.requireNonNull(currencyCode, FIELD_CURRENCY_CODE);
        Currency currency;
        try {
            currency = Currency.getInstance(currencyCode);
        } catch (IllegalArgumentException e) {
            throw new InvalidPaymentException(MSG_UNKNOWN_CURRENCY.formatted(currencyCode));
        }
        return new Money(amount, currency);
    }
}
