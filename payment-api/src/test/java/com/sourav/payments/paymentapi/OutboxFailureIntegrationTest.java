package com.sourav.payments.paymentapi;

import com.sourav.payments.paymentapi.application.CreatePaymentCommand;
import com.sourav.payments.paymentapi.application.PaymentService;
import com.sourav.payments.paymentapi.application.port.out.PaymentOutbox;
import com.sourav.payments.paymentapi.domain.IdempotencyKey;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.willThrow;

/** Proves the shared transaction: the payment is inserted first, then rolled back when the outbox fails. */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class OutboxFailureIntegrationTest {

    @Autowired
    PaymentService service;

    @Autowired
    JdbcTemplate jdbc;

    @MockitoBean
    PaymentOutbox outbox;

    @Test
    void failedOutboxWriteRollsBackThePayment() {
        var failure = new IllegalStateException("outbox failed");
        willThrow(failure).given(outbox).addPaymentCreated(any());
        var command = new CreatePaymentCommand(new IdempotencyKey("key-1"), BigDecimal.TEN, "EUR", "DE001", "DE002");

        assertThatThrownBy(() -> service.createPayment(command)).isSameAs(failure);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM payment.payments", Integer.class)).isZero();
    }
}
