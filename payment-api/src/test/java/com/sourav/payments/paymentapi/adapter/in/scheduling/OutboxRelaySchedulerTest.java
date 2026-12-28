package com.sourav.payments.paymentapi.adapter.in.scheduling;

import com.sourav.payments.paymentapi.application.OutboxRelay;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;

/** Starts only the scheduler, with the real settings from application.yml. */
class OutboxRelaySchedulerTest {

    private final OutboxRelay relay = mock(OutboxRelay.class);
    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(Scheduling.class, OutboxRelayScheduler.class)
            .withBean(OutboxRelay.class, () -> relay);

    @Test
    void runsTheRelayRepeatedly() {
        context.withPropertyValues("payment.outbox.relay.enabled=true", "payment.outbox.relay.delay=10ms")
                .run(started -> then(relay).should(timeout(5000).atLeast(2)).publishBatch(50));
    }

    @Test
    void canBeDisabled() {
        context.withPropertyValues("payment.outbox.relay.enabled=false")
                .run(started -> assertThat(started).hasNotFailed().doesNotHaveBean(OutboxRelayScheduler.class));
    }

    @Configuration(proxyBeanMethods = false)
    @EnableScheduling
    static class Scheduling {
    }
}
