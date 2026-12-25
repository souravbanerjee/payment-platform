package com.sourav.payments.paymentapi;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class PaymentApiApplicationTests {

    /** Also runs the Flyway migrations and Hibernate's schema validation. */
    @Test
    void contextLoads() {
    }
}
