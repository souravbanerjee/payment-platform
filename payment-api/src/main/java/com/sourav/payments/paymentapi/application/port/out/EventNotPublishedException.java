package com.sourav.payments.paymentapi.application.port.out;

import static com.sourav.payments.paymentapi.application.ApplicationConstants.MSG_EVENT_NOT_PUBLISHED;

/** Thrown when an event could not be sent, or its delivery was not confirmed. */
public class EventNotPublishedException extends RuntimeException {

    public EventNotPublishedException(OutboxEvent event, Throwable cause) {
        super(MSG_EVENT_NOT_PUBLISHED.formatted(event.id()), cause);
    }
}
