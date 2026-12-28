package com.sourav.payments.paymentapi;

import com.sourav.payments.events.PaymentCreated;
import com.sourav.payments.paymentapi.application.CreatePaymentCommand;
import com.sourav.payments.paymentapi.application.IdempotencyKeyReusedException;
import com.sourav.payments.paymentapi.application.PaymentService;
import com.sourav.payments.paymentapi.application.port.out.PaymentOutbox;
import com.sourav.payments.paymentapi.domain.IdempotencyKey;
import com.sourav.payments.paymentapi.domain.Money;
import com.sourav.payments.paymentapi.domain.Payment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Checks which outbox rows are written to a real PostgreSQL when payments are created. */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class OutboxIntegrationTest {

    private static final String ACCOUNT_TOO_LONG_FOR_COLUMN = "D".repeat(35);

    @Autowired
    PaymentService service;

    @Autowired
    PaymentOutbox outbox;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    JsonMapper jsonMapper;

    private final IdempotencyKey key = new IdempotencyKey(UUID.randomUUID().toString());

    @BeforeEach
    void emptyOutbox() {
        jdbc.update("DELETE FROM payment.outbox_events");
    }

    @Test
    void newPaymentWritesOneUnpublishedEvent() {
        var payment = service.createPayment(command("10.50", "DE001")).payment();

        // queryForMap fails unless there is exactly one row.
        var row = jdbc.queryForMap("SELECT *, payload::text AS json FROM payment.outbox_events");
        assertThat(row)
                .containsEntry("aggregate_type", "Payment")
                .containsEntry("aggregate_id", payment.id().value())
                .containsEntry("event_type", "PaymentCreated")
                .containsEntry("published_at", null);
        var event = jsonMapper.readValue((String) row.get("json"), PaymentCreated.class);
        assertThat(event).isEqualTo(new PaymentCreated((UUID) row.get("event_id"), payment.id().value(),
                new BigDecimal("10.50"), "EUR", "DE001", "DE002", payment.createdAt()));
    }

    @Test
    void replayWritesNoSecondEvent() {
        service.createPayment(command("10.50", "DE001"));

        assertThat(service.createPayment(command("10.50", "DE001")).created()).isFalse();
        assertThat(storedEvents()).isEqualTo(1);
    }

    @Test
    void rejectedKeyReuseWritesNoSecondEvent() {
        service.createPayment(command("10.50", "DE001"));

        assertThatThrownBy(() -> service.createPayment(command("99.00", "DE001")))
                .isInstanceOf(IdempotencyKeyReusedException.class);
        assertThat(storedEvents()).isEqualTo(1);
    }

    @Test
    void failedPaymentInsertLeavesNoEvent() {
        assertThatThrownBy(() -> service.createPayment(command("10.50", ACCOUNT_TOO_LONG_FOR_COLUMN)))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(storedEvents()).isZero();
    }

    @Test
    void eventCannotBeAddedOutsideATransaction() {
        var payment = Payment.create(key, Money.of(BigDecimal.TEN, "EUR"), "DE001", "DE002",
                Instant.parse("2026-12-22T10:00:00Z"));

        assertThatThrownBy(() -> outbox.addPaymentCreated(payment))
                .isInstanceOf(IllegalTransactionStateException.class);
        assertThat(storedEvents()).isZero();
    }

    private CreatePaymentCommand command(String amount, String debtorAccount) {
        return new CreatePaymentCommand(key, new BigDecimal(amount), "EUR", debtorAccount, "DE002");
    }

    private Integer storedEvents() {
        return jdbc.queryForObject("SELECT count(*) FROM payment.outbox_events", Integer.class);
    }
}
