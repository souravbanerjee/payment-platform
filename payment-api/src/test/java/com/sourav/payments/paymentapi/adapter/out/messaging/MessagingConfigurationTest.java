package com.sourav.payments.paymentapi.adapter.out.messaging;

import com.sourav.payments.paymentapi.application.port.out.EventNotPublishedException;
import com.sourav.payments.paymentapi.application.port.out.OutboxEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Uses the real KafkaTemplate with a broker address where nothing is listening. */
@ExtendWith(OutputCaptureExtension.class)
class MessagingConfigurationTest {

    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(KafkaAutoConfiguration.class))
            .withUserConfiguration(MessagingConfiguration.class, KafkaEventPublisher.class)
            .withPropertyValues("spring.kafka.bootstrap-servers=localhost:1",
                    "spring.kafka.producer.properties.max.block.ms=200");

    @Test
    void failedSendDoesNotLogTheEvent(CapturedOutput output) {
        var event = new OutboxEvent(1, UUID.randomUUID(), "{\"amount\": 10}");

        context.run(started -> assertThatThrownBy(() -> started.getBean(KafkaEventPublisher.class).publish(event))
                .isInstanceOf(EventNotPublishedException.class));

        assertThat(output).doesNotContain(event.payload(), event.aggregateId().toString());
    }
}
