-- Events waiting to be published. Each row is written in the same transaction as the change it describes.
CREATE TABLE outbox_events
(
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_id       UUID         NOT NULL,
    aggregate_type VARCHAR(50)  NOT NULL,
    aggregate_id   UUID         NOT NULL,
    event_type     VARCHAR(100) NOT NULL,
    payload        JSONB        NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL,
    published_at   TIMESTAMPTZ,
    CONSTRAINT uq_outbox_events_event_id UNIQUE (event_id)
);

-- For the relay: read unpublished rows in id order. Published rows are not in the index, so it stays small.
CREATE INDEX ix_outbox_events_unpublished ON outbox_events (id) WHERE published_at IS NULL;
