# Payment Platform

An event-driven payment processing platform built with **Java 21, Spring Boot 4, Apache Kafka and PostgreSQL**.

> Work in progress — built step by step. See the milestones below.

## Services

| Service | Port | Responsibility |
|---|---|---|
| payment-api | 8081 | REST API to create and query payments; writes the outbox |
| fraud-check | 8082 | Consumes new payments, applies rules, approves or rejects |
| ledger | 8083 | Double-entry bookkeeping for approved payments |
| notification | 8084 | Reports the final result |

## Run locally

```bash
docker compose up -d          # Kafka, Kafka UI (http://localhost:8090), PostgreSQL
mvn clean verify              # build and test all modules
```

Then start any service from your IDE and check `http://localhost:8081/actuator/health`.

## Idempotent payments

`POST /api/v1/payments` requires an `Idempotency-Key` header, so a client can safely retry a request.
The key is 1–255 visible ASCII characters without spaces. It is case-sensitive and never trimmed by the API.

| Request | Response |
|---|---|
| New key | `201` with the new payment |
| Same key, same amount, currency, debtor and creditor | `200` with the current state of the original payment |
| Same key, different details | `422` |
| Key missing, invalid or sent in more than one header | `400` |

Both `201` and `200` include a `Location` header. Errors are returned as Problem Details.
If identical requests arrive at the same moment, only one payment is created and every caller gets it.

## Transactional outbox

payment-api never sends to Kafka while it handles a request. Events reach Kafka in two steps:

1. `POST /api/v1/payments` stores the payment and a `PaymentCreated` event in the same database transaction.
   The event is a row in `payment.outbox_events`, so either both are stored or neither is.
2. A scheduled relay reads the unpublished rows, oldest first, and sends them to the Kafka topic `payments.created`.
   The message key is the payment id. After Kafka confirms an event, the relay sets its `published_at`.

If Kafka is down, payments are still accepted. Their events wait in the outbox, and the relay keeps retrying.

Delivery is **at least once**: after a crash, an event can be sent again.
Consumers must ignore an `eventId` they have already handled.

To see the events locally, start payment-api with the Spring profile `local` and create a payment:

```bash
curl -i http://localhost:8081/api/v1/payments \
  -H 'Content-Type: application/json' -H 'Idempotency-Key: demo-1' \
  -d '{"amount": 10.50, "currency": "EUR", "debtorAccount": "DE001", "creditorAccount": "DE002"}'

# The outbox: published_at is filled in after about a second
docker exec postgres psql -U payments -d payments \
  -c 'SELECT event_id, aggregate_id, published_at FROM payment.outbox_events ORDER BY id'

# The topic, with the payment id as key (stop with Ctrl+C)
docker exec -it kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 \
  --topic payments.created --from-beginning --property print.key=true
```

You can also browse the topic in Kafka UI at http://localhost:8090.

The reasons for this design are in [ADR 2](docs/adr/0002-transactional-outbox.md).

## Milestones

- [x] Week 1 — project skeleton, Docker Compose
- [x] Week 2 — payment-api domain and REST
- [x] Week 3 — transactional outbox, Kafka relay
- [ ] Week 4 — fraud-check
- [ ] Weeks 5–6 — ledger, Testcontainers, CI
- [ ] Weeks 7–8 — retries, metrics, Kubernetes
