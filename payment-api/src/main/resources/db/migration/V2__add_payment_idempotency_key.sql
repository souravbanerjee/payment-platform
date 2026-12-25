ALTER TABLE payments
    ADD COLUMN idempotency_key VARCHAR(255);

-- Payments created before this migration have no client key, so give each a unique one.
UPDATE payments
SET idempotency_key = 'legacy-' || id;

ALTER TABLE payments
    ALTER COLUMN idempotency_key SET NOT NULL,
    ADD CONSTRAINT uq_payments_idempotency_key UNIQUE (idempotency_key);
