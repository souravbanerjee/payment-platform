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

## Milestones

- [x] Week 1 — project skeleton, Docker Compose
- [ ] Week 2 — payment-api domain and REST
- [ ] Weeks 3–4 — outbox, Kafka, fraud-check
- [ ] Weeks 5–6 — ledger, Testcontainers, CI
- [ ] Weeks 7–8 — retries, metrics, Kubernetes
