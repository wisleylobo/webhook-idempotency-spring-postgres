CREATE TABLE IF NOT EXISTS webhook_events (
    event_id      VARCHAR(128) PRIMARY KEY,
    payload_hash  CHAR(64)     NOT NULL,
    status        VARCHAR(24)  NOT NULL,
    received_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    processed_at  TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS ledger_entries (
    id            BIGSERIAL    PRIMARY KEY,
    event_id      VARCHAR(128) NOT NULL UNIQUE REFERENCES webhook_events(event_id),
    amount_cents  BIGINT       NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
