# 2. Publish events through a transactional outbox

Status: accepted

## Context
Creating a payment must do two things: store it in PostgreSQL and publish `PaymentCreated` to Kafka. The two systems share no transaction (the dual-write problem). If the application crashes between the two writes, either a stored payment has no event, or an event describes a payment that does not exist.

## Decision
payment-api writes the event to the table `outbox_events` in the same database transaction as the payment. A scheduled relay in payment-api publishes the waiting events to `payments.created`, with the payment id as key.

- **Polling, not change data capture.** The relay queries the table every second. Debezium would read the database log instead, but needs Kafka Connect and logical replication. Polling is simpler to run and explain. Debezium remains a possible later upgrade.
- **`FOR UPDATE` without `SKIP LOCKED`.** With several application instances, a second relay waits for the first. With `SKIP LOCKED` it could publish a later event of the same payment first.
- **Stop at the first failure.** The rest of the batch waits for the next run, so no event overtakes a failed one.
- **Keep the transaction open while sending.** The row locks must last until the events are marked as published. Producer timeouts limit how long one send can block: 5 seconds to get started, then 10 seconds for delivery.

## Consequences
- A stored payment always has its event, and payments are accepted while Kafka is down.
- Delivery is at least once. If the application crashes after a send but before the commit, the event is sent again with the same event id. Consumers must ignore event ids they have already handled.
- Events arrive with a short delay, normally about a second.
- Only one relay publishes at a time, so more instances do not increase throughput.
- One event that can never be sent blocks all later events until someone fixes it.
- The relay holds a database connection while it sends.

## Known limits
- Payments created before migration V3 have no outbox row, so no event is published for them.
- All events go to one topic for now. A second event type needs a rule that maps types to topics.
- Published rows are never deleted, so the table keeps growing.
