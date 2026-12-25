package com.sourav.payments.paymentapi.domain;

import java.time.Instant;

/** Shared test values for the domain tests. */
final class TestData {

    static final String EUR = "EUR";
    static final String JPY = "JPY";
    static final String UNKNOWN_CURRENCY = "ABC";
    static final String NON_MONETARY_CURRENCY = "XAU";

    static final String AMOUNT_10_5 = "10.5";
    static final String AMOUNT_10_50 = "10.50";
    static final String AMOUNT_10_5000 = "10.5000";
    static final String AMOUNT_100 = "100";
    static final String AMOUNT_100_0000 = "100.0000";
    static final String AMOUNT_TOO_PRECISE_EUR = "10.001";
    static final String AMOUNT_TOO_PRECISE_JPY = "1.5";
    static final String ZERO = "0";
    static final String MINUS_ONE = "-1";
    static final String MINUS_ONE_CENT = "-0.01";
    static final int EUR_DECIMALS = 2;

    static final String DEBTOR_ACCOUNT = "DE001";
    static final String CREDITOR_ACCOUNT = "DE002";
    static final String OTHER_ACCOUNT = "DE003";
    static final String EMPTY = "";
    static final String BLANK = " ";

    static final String KEY_UUID = "6f1c2a9e-4b7d-4e55-9a0b-3d2f8c1e7a64";
    static final String KEY_FIRST_AND_LAST_VISIBLE_ASCII = "!~";
    static final String KEY_WITH_SPACE = "key 1";
    static final String KEY_WITH_TRAILING_SPACE = "key-1 ";
    static final String KEY_WITH_NEWLINE = "key-1\n";
    static final String KEY_NOT_ASCII = "schl\u00fcssel-1";

    static final Instant T0 = Instant.parse("2026-12-22T10:00:00Z");
    static final Instant T1 = T0.plusSeconds(5);

    private TestData() {
    }
}
