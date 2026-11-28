CREATE TABLE fraud_rule (
    id_fraud_rule BIGSERIAL PRIMARY KEY,
    code VARCHAR(50) NOT NULL,
    description VARCHAR(255) NOT NULL,
    threshold NUMERIC(19,4) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_fraud_rule_code UNIQUE (code)
);

INSERT INTO fraud_rule (code, description, threshold) VALUES
    ('MAX_AMOUNT_PEN', 'Maximum amount per transfer in PEN', 5000.0000),
    ('MAX_AMOUNT_USD', 'Maximum amount per transfer in USD', 1500.0000),
    ('MAX_TX_PER_MINUTE', 'Maximum transfers from the same source account in the last minute', 5.0000);

CREATE TABLE fraud_check (
    id_fraud_check BIGSERIAL PRIMARY KEY,
    transfer_id UUID NOT NULL,
    source_account VARCHAR(50) NOT NULL,
    target_account VARCHAR(50) NOT NULL,
    amount NUMERIC(19,4) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    result VARCHAR(20) NOT NULL,
    rule_code VARCHAR(50),
    reason VARCHAR(255),
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_fraud_check_transfer UNIQUE (transfer_id)
);

CREATE INDEX idx_fraud_check_source_created ON fraud_check(source_account, created_at);

CREATE TABLE outbox_event (
    id_outbox_event BIGSERIAL PRIMARY KEY,
    aggregate_id UUID NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    payload JSONB NOT NULL,
    created_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMP WITHOUT TIME ZONE
);

CREATE INDEX idx_outbox_pending ON outbox_event(id_outbox_event) WHERE published_at IS NULL;

CREATE TABLE processed_message (
    message_id VARCHAR(255) PRIMARY KEY,
    processed_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);