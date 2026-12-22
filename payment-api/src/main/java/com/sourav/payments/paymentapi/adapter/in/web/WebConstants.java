package com.sourav.payments.paymentapi.adapter.in.web;

/** Paths, validation limits and error titles of the REST API. */
final class WebConstants {

    static final String PAYMENTS_PATH = "/payments";
    static final String ID_PATH = "/{id}";

    static final int AMOUNT_INTEGER_DIGITS = 15;
    static final int AMOUNT_FRACTION_DIGITS = 4;
    static final int ACCOUNT_MAX_LENGTH = 34;
    static final String CURRENCY_PATTERN = "[A-Z]{3}";
    static final String MSG_CURRENCY_PATTERN = "must be an ISO 4217 code such as EUR";

    static final String TITLE_PAYMENT_NOT_FOUND = "Payment not found";
    static final String TITLE_INVALID_PAYMENT = "Invalid payment";

    private WebConstants() {
    }
}
