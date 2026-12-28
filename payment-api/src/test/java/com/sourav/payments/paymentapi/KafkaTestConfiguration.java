package com.sourav.payments.paymentapi;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.kafka.KafkaContainer;

/** Starts a throwaway Kafka broker on a random port, with the same image as docker-compose.yml. */
@TestConfiguration(proxyBeanMethods = false)
class KafkaTestConfiguration {

    private static final String KAFKA_IMAGE = "apache/kafka:4.0.0";

    @Bean
    @ServiceConnection
    KafkaContainer kafka() {
        return new KafkaContainer(KAFKA_IMAGE);
    }
}
