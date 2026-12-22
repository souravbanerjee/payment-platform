# 1. Use Kafka for communication between services

Status: accepted

## Context
Payments move through several steps (fraud check, ledger booking, notification). Services must stay independent and a slow or failed step must not block payment intake.

## Decision
Services communicate only through Kafka events. No service calls another service's REST API.

## Consequences
- Each service can be deployed and scaled on its own.
- Processing is eventually consistent; payment status is updated asynchronously.
- Consumers must be idempotent, because Kafka delivers at least once.
