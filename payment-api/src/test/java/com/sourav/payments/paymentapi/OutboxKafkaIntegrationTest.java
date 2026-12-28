package com.sourav.payments.paymentapi;

import com.sourav.payments.events.PaymentCreated;
import com.sourav.payments.paymentapi.application.OutboxRelay;
import com.sourav.payments.paymentapi.application.port.out.PaymentRepository;
import com.sourav.payments.paymentapi.domain.PaymentId;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Follows one payment from the POST request, through the outbox, to a real Kafka topic. */
@SpringBootTest
@AutoConfigureMockMvc
@Import({PostgresTestConfiguration.class, KafkaTestConfiguration.class})
@Testcontainers(disabledWithoutDocker = true)
class OutboxKafkaIntegrationTest {

    private static final String TOPIC = "payments.created";

    @Autowired
    MockMvcTester mvc;

    @Autowired
    OutboxRelay relay;

    @Autowired
    PaymentRepository payments;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    JsonMapper jsonMapper;

    @Autowired
    KafkaContainer kafka;

    /** Calls the relay directly: when it returns, Kafka has confirmed the event, so the test never has to wait. */
    @Test
    @Timeout(60)
    void createdPaymentIsPublishedOnce() {
        assertThat(mvc.post().uri("/api/v1/payments")
                .header("Idempotency-Key", "key-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"amount": 10.50, "currency": "EUR", "debtorAccount": "DE001", "creditorAccount": "DE002"}
                        """)).hasStatus(HttpStatus.CREATED);
        assertThat(outboxRow()).containsEntry("published_at", null);

        relay.publishBatch(10);
        relay.publishBatch(10); // nothing left to send

        var row = outboxRow();
        assertThat(row.get("published_at")).isNotNull();

        var records = readTopic();
        assertThat(records).hasSize(1);
        var paymentId = (UUID) row.get("aggregate_id");
        assertThat(records.getFirst().key()).isEqualTo(paymentId.toString());

        var payment = payments.findById(new PaymentId(paymentId)).orElseThrow();
        assertThat(jsonMapper.readValue(records.getFirst().value(), PaymentCreated.class))
                .isEqualTo(new PaymentCreated((UUID) row.get("event_id"), paymentId,
                        new BigDecimal("10.50"), "EUR", "DE001", "DE002", payment.createdAt()));
    }

    /** Fails unless the outbox has exactly one row. */
    private Map<String, Object> outboxRow() {
        return jdbc.queryForMap("SELECT event_id, aggregate_id, published_at FROM payment.outbox_events");
    }

    /** Reads every record from the start of the topic to its current end. */
    private List<ConsumerRecord<String, String>> readTopic() {
        Map<String, Object> config = Map.of(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        try (var consumer = new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer())) {
            var partitions = consumer.partitionsFor(TOPIC).stream()
                    .map(info -> new TopicPartition(info.topic(), info.partition()))
                    .toList();
            consumer.assign(partitions);
            consumer.seekToBeginning(partitions);
            var end = consumer.endOffsets(partitions);

            var records = new ArrayList<ConsumerRecord<String, String>>();
            while (partitions.stream().anyMatch(partition -> consumer.position(partition) < end.get(partition))) {
                consumer.poll(Duration.ofMillis(100)).forEach(records::add);
            }
            return records;
        }
    }
}
