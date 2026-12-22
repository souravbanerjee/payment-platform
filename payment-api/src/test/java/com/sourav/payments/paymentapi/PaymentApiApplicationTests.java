package com.sourav.payments.paymentapi;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@Disabled(PaymentApiApplicationTests.NEEDS_DATABASE)
class PaymentApiApplicationTests {

    static final String NEEDS_DATABASE =
            "Needs PostgreSQL since the persistence step; re-enabled with Testcontainers later";

    @Test
    void contextLoads() {
    }
}
