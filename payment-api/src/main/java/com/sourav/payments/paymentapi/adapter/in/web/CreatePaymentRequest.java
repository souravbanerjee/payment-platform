package com.sourav.payments.paymentapi.adapter.in.web;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

import static com.sourav.payments.paymentapi.adapter.in.web.WebConstants.ACCOUNT_MAX_LENGTH;
import static com.sourav.payments.paymentapi.adapter.in.web.WebConstants.AMOUNT_FRACTION_DIGITS;
import static com.sourav.payments.paymentapi.adapter.in.web.WebConstants.AMOUNT_INTEGER_DIGITS;
import static com.sourav.payments.paymentapi.adapter.in.web.WebConstants.CURRENCY_PATTERN;
import static com.sourav.payments.paymentapi.adapter.in.web.WebConstants.MSG_CURRENCY_PATTERN;

/** JSON body of POST /payments. Checks the request shape; business rules stay in the domain. */
record CreatePaymentRequest(
        @NotNull @Positive @Digits(integer = AMOUNT_INTEGER_DIGITS, fraction = AMOUNT_FRACTION_DIGITS)
        BigDecimal amount,
        @NotNull @Pattern(regexp = CURRENCY_PATTERN, message = MSG_CURRENCY_PATTERN)
        String currency,
        @NotBlank @Size(max = ACCOUNT_MAX_LENGTH)
        String debtorAccount,
        @NotBlank @Size(max = ACCOUNT_MAX_LENGTH)
        String creditorAccount) {
}
