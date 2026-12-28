package com.sourav.payments.paymentapi.application;

import com.sourav.payments.paymentapi.application.port.out.EventNotPublishedException;
import com.sourav.payments.paymentapi.application.port.out.EventPublisher;
import com.sourav.payments.paymentapi.application.port.out.OutboxEvent;
import com.sourav.payments.paymentapi.application.port.out.PaymentOutbox;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;

@ExtendWith(OutputCaptureExtension.class)
class OutboxRelayTest {

    private static final int BATCH_SIZE = 10;
    private static final OutboxEvent FIRST = new OutboxEvent(1, UUID.randomUUID(), "{}");
    private static final OutboxEvent SECOND = new OutboxEvent(2, UUID.randomUUID(), "{}");
    private static final OutboxEvent THIRD = new OutboxEvent(3, UUID.randomUUID(), "{}");

    private final PaymentOutbox outbox = mock(PaymentOutbox.class);
    private final EventPublisher publisher = mock(EventPublisher.class);
    private final OutboxRelay relay = new OutboxRelay(outbox, publisher);

    @Test
    void marksEachEventAfterItWasPublished() {
        given(outbox.lockUnpublished(BATCH_SIZE)).willReturn(List.of(FIRST, SECOND));

        relay.publishBatch(BATCH_SIZE);

        var order = inOrder(publisher, outbox);
        then(publisher).should(order).publish(FIRST);
        then(outbox).should(order).markPublished(eq(FIRST), any());
        then(publisher).should(order).publish(SECOND);
        then(outbox).should(order).markPublished(eq(SECOND), any());
    }

    @Test
    void failedEventStopsTheBatch() {
        given(outbox.lockUnpublished(BATCH_SIZE)).willReturn(List.of(FIRST, SECOND, THIRD));
        willThrow(new EventNotPublishedException(SECOND, null)).given(publisher).publish(SECOND);

        relay.publishBatch(BATCH_SIZE);

        then(publisher).should().publish(FIRST);
        then(publisher).should().publish(SECOND);
        then(publisher).shouldHaveNoMoreInteractions();
        then(outbox).should().lockUnpublished(BATCH_SIZE);
        then(outbox).should().markPublished(eq(FIRST), any());
        then(outbox).shouldHaveNoMoreInteractions();
    }

    @Test
    void failureIsLoggedWithItsRootCauseButWithoutStackTrace(CapturedOutput output) {
        var cause = new IllegalStateException("send failed", new IllegalStateException("broker not reachable"));
        given(outbox.lockUnpublished(BATCH_SIZE)).willReturn(List.of(FIRST));
        willThrow(new EventNotPublishedException(FIRST, cause)).given(publisher).publish(FIRST);

        relay.publishBatch(BATCH_SIZE);

        assertThat(output).contains("stopped at event 1", "broker not reachable")
                .doesNotContain("IllegalStateException", "\tat ");
    }

    @Test
    void emptyOutboxPublishesNothing() {
        given(outbox.lockUnpublished(BATCH_SIZE)).willReturn(List.of());

        relay.publishBatch(BATCH_SIZE);

        then(publisher).shouldHaveNoInteractions();
    }
}
