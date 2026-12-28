package com.sourav.payments.paymentapi;

import com.sourav.payments.paymentapi.application.port.out.DuplicateIdempotencyKeyException;
import com.sourav.payments.paymentapi.application.port.out.PaymentRepository;
import com.sourav.payments.paymentapi.domain.IdempotencyKey;
import com.sourav.payments.paymentapi.domain.Money;
import com.sourav.payments.paymentapi.domain.Payment;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Runs the idempotency rules through the web layer against a real PostgreSQL. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class IdempotencyIntegrationTest {

    private static final String PAYMENTS = "/api/v1/payments";
    private static final String BODY = """
            {"amount": %s, "currency": "EUR", "debtorAccount": "DE001", "creditorAccount": "DE002"}
            """;
    private static final int SIMULTANEOUS_REQUESTS = 4;

    @Autowired
    MockMvcTester mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PaymentRepository payments;

    // A new key per test, so the tests do not affect each other.
    private final String key = UUID.randomUUID().toString();

    @Test
    void firstRequestCreatesPayment() {
        assertThat(post("10.50")).hasStatus(HttpStatus.CREATED);
        assertThat(storedPayments()).isEqualTo(1);
    }

    @Test
    void repeatedRequestReturnsSamePayment() {
        var first = post("10.50");
        var repeated = post("10.50");

        assertThat(repeated).hasStatusOk();
        assertThat(bodyOf(repeated)).isEqualTo(bodyOf(first));
        assertThat(storedPayments()).isEqualTo(1);
    }

    @Test
    void sameKeyWithDifferentDetailsIsRejected() {
        assertThat(post("10.50")).hasStatus(HttpStatus.CREATED);

        assertThat(post("99.00")).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT)
                .hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(storedPayments()).isEqualTo(1);
    }

    @Test
    void amountScaleInTheDatabaseDoesNotMatter() {
        assertThat(post("10.5")).hasStatus(HttpStatus.CREATED);

        assertThat(storedAmount()).isEqualTo(new BigDecimal("10.5000"));
        assertThat(post("10.5")).hasStatusOk();
        assertThat(post("10.5000")).hasStatusOk();
    }

    @RepeatedTest(10)
    void simultaneousRequestsCreateOnePayment() throws Exception {
        var responses = postSimultaneously(Collections.nCopies(SIMULTANEOUS_REQUESTS, "10.50"));

        // One request creates the payment, all others get the same one.
        var expected = new ArrayList<>(Collections.nCopies(SIMULTANEOUS_REQUESTS - 1, 200));
        expected.add(201);
        assertThat(responses).extracting(response -> response.getResponse().getStatus())
                .containsExactlyInAnyOrderElementsOf(expected);
        assertThat(responses).extracting(IdempotencyIntegrationTest::bodyOf).containsOnly(bodyOf(responses.getFirst()));
        assertThat(storedPayments()).isEqualTo(1);
        assertThat(storedEvents()).isEqualTo(1);
    }

    @RepeatedTest(10)
    void simultaneousRequestsWithDifferentDetailsCreateOnePayment() throws Exception {
        var amounts = List.of("10.50", "20.50", "30.50", "40.50");

        var responses = postSimultaneously(amounts);

        // One request creates the payment, all others are rejected.
        var statuses = responses.stream().map(response -> response.getResponse().getStatus()).toList();
        assertThat(statuses).containsExactlyInAnyOrder(201, 422, 422, 422);
        assertThat(storedPayments()).isEqualTo(1);
        // Responses are in request order, so this is the amount the successful caller sent.
        assertThat(storedAmount()).isEqualByComparingTo(amounts.get(statuses.indexOf(201)));
    }

    /** Skips the lookup, so the insert always reaches the real unique constraint. */
    @Test
    void uniqueConstraintIsReportedAsDuplicateKey() {
        var first = newPayment();
        payments.save(first);

        assertThatThrownBy(() -> payments.save(newPayment())).isInstanceOf(DuplicateIdempotencyKeyException.class);
        assertThat(payments.findByIdempotencyKey(new IdempotencyKey(key))).get()
                .usingRecursiveComparison().isEqualTo(first);
    }

    private Payment newPayment() {
        return Payment.create(new IdempotencyKey(key), Money.of(BigDecimal.TEN, "EUR"), "DE001", "DE002",
                Instant.parse("2026-12-22T10:00:00Z"));
    }

    /** Sends one request per amount and returns the responses in the same order. */
    private List<MvcTestResult> postSimultaneously(List<String> amounts) throws Exception {
        var ready = new CountDownLatch(amounts.size());
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(amounts.size())) {
            var pending = new ArrayList<Future<MvcTestResult>>();
            for (var amount : amounts) {
                pending.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return post(amount);
                }));
            }
            ready.await();
            start.countDown();

            var responses = new ArrayList<MvcTestResult>();
            for (var response : pending) {
                responses.add(response.get(30, TimeUnit.SECONDS));
            }
            return responses;
        }
    }

    private MvcTestResult post(String amount) {
        return mvc.post().uri(PAYMENTS)
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content(BODY.formatted(amount))
                .exchange();
    }

    private static String bodyOf(MvcTestResult response) {
        return new String(response.getResponse().getContentAsByteArray());
    }

    private Integer storedPayments() {
        return jdbc.queryForObject(
                "SELECT count(*) FROM payment.payments WHERE idempotency_key = ?", Integer.class, key);
    }

    private Integer storedEvents() {
        return jdbc.queryForObject("""
                SELECT count(*) FROM payment.outbox_events
                WHERE aggregate_id IN (SELECT id FROM payment.payments WHERE idempotency_key = ?)
                """, Integer.class, key);
    }

    private BigDecimal storedAmount() {
        return jdbc.queryForObject(
                "SELECT amount FROM payment.payments WHERE idempotency_key = ?", BigDecimal.class, key);
    }
}
