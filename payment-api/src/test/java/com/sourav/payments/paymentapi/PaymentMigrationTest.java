package com.sourav.payments.paymentapi;

import com.sourav.payments.paymentapi.application.port.out.PaymentRepository;
import com.sourav.payments.paymentapi.domain.Money;
import com.sourav.payments.paymentapi.domain.PaymentId;
import com.sourav.payments.paymentapi.domain.PaymentStatus;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Checks that payments stored before idempotency keys existed survive the V2 migration. */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class PaymentMigrationTest {

    private static final UUID FIRST_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SECOND_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final Instant CREATED_AT = Instant.parse("2026-12-01T10:00:00Z");

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PaymentRepository payments;

    @Test
    void oldPaymentsGetUniqueKeys() {
        var keys = jdbc.queryForList("SELECT idempotency_key FROM payment.payments", String.class);

        assertThat(keys).hasSize(2).doesNotContainNull().doesNotHaveDuplicates();
    }

    @Test
    void oldPaymentCanStillBeRead() {
        var payment = payments.findById(new PaymentId(FIRST_ID)).orElseThrow();

        assertThat(payment.money()).isEqualTo(Money.of(new BigDecimal("10.50"), "EUR"));
        assertThat(payment.debtorAccount()).isEqualTo("DE001");
        assertThat(payment.creditorAccount()).isEqualTo("DE002");
        assertThat(payment.status()).isEqualTo(PaymentStatus.PENDING);
        assertThat(payment.createdAt()).isEqualTo(CREATED_AT);
        assertThat(payments.findByIdempotencyKey(payment.idempotencyKey())).get()
                .usingRecursiveComparison().isEqualTo(payment);
    }

    /** Stops at V1 to insert old payments, then runs the remaining migrations. */
    @TestConfiguration(proxyBeanMethods = false)
    static class MigrateWithOldPayments {

        @Bean
        FlywayMigrationStrategy migrationStrategy() {
            return flyway -> {
                Flyway.configure().configuration(flyway.getConfiguration()).target("1").load().migrate();

                var jdbc = new JdbcTemplate(flyway.getConfiguration().getDataSource());
                insertOldPayment(jdbc, FIRST_ID);
                insertOldPayment(jdbc, SECOND_ID);

                flyway.migrate();
            };
        }

        private static void insertOldPayment(JdbcTemplate jdbc, UUID id) {
            jdbc.update("""
                    INSERT INTO payment.payments (id, amount, currency, debtor_account, creditor_account,
                                                  status, created_at, updated_at, version)
                    VALUES (?, 10.50, 'EUR', 'DE001', 'DE002', 'PENDING', ?::timestamptz, ?::timestamptz, 0)
                    """, id, CREATED_AT.toString(), CREATED_AT.toString());
        }
    }
}
