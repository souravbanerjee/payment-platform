package com.sourav.payments.paymentapi.adapter.in.web;

import java.time.Instant;

/** Shared test values for the web layer tests. */
final class WebTestData {

    static final String EUR = "EUR";
    static final String AMOUNT = "10.50";
    static final String DEBTOR_ACCOUNT = "DE001";
    static final String CREDITOR_ACCOUNT = "DE002";
    static final String UNKNOWN_CURRENCY = "ABC";
    static final String IDEMPOTENCY_KEY = "6f1c2a9e-4b7d-4e55-9a0b-3d2f8c1e7a64";
    static final String BLANK_KEY = " ";
    static final String KEY_WITH_SPACE = "key 1";
    static final String KEY_WITH_COMMA = "key-1,key-2";
    static final Instant T0 = Instant.parse("2026-12-22T10:00:00Z");

    static final String BASE_URL = "http://localhost";
    static final String PAYMENTS_V1 = "/api/v1/payments";
    static final String PAYMENT_BY_ID_V1 = "/api/v1/payments/{id}";
    static final String PAYMENTS_UNSUPPORTED_VERSION = "/api/v2/payments";
    static final String PATH_SEPARATOR = "/";
    static final String INVALID_ID = "not-a-uuid";

    static final String VALID_BODY = """
            {"amount": 10.50, "currency": "EUR", "debtorAccount": "DE001", "creditorAccount": "DE002"}
            """;
    static final String INVALID_BODY = """
            {"amount": -1, "currency": "euro", "debtorAccount": "", "creditorAccount": "DE002"}
            """;
    static final String MALFORMED_JSON = "{not json";

    static final String JSON_ID = "$.id";
    static final String JSON_STATUS = "$.status";
    static final String JSON_CURRENCY = "$.currency";
    static final String JSON_DEBTOR_ACCOUNT = "$.debtorAccount";
    static final String JSON_TITLE = "$.title";
    static final String JSON_DETAIL = "$.detail";

    private WebTestData() {
    }
}
