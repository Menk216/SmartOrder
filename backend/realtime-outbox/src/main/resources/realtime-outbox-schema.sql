CREATE TABLE IF NOT EXISTS realtime_outbox (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    routing_key VARCHAR(128) NOT NULL,
    payload VARCHAR(128) NOT NULL,
    status VARCHAR(16) NOT NULL,
    created_at BIGINT NOT NULL,
    available_at BIGINT NOT NULL,
    failures INT NOT NULL,
    claim_token VARCHAR(36),
    failed_at BIGINT,
    last_error VARCHAR(64),
    INDEX idx_realtime_outbox_dispatch (status, available_at, id)
);
