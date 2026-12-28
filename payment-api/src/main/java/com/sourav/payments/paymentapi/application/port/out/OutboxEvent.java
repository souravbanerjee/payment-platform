package com.sourav.payments.paymentapi.application.port.out;

import java.util.UUID;

/** A recorded event that is ready to be published. The payload is the event as JSON. */
public record OutboxEvent(long id, UUID aggregateId, String payload) {
}
