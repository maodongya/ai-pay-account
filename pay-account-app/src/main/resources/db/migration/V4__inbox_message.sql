CREATE TABLE IF NOT EXISTS inbox_message (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    tenant_id       VARCHAR(64)  NOT NULL,
    message_id      VARCHAR(128) NOT NULL,
    topic           VARCHAR(128) NOT NULL,
    tag             VARCHAR(64)  NULL,
    business_key    VARCHAR(256) NOT NULL COMMENT 'tenantId:bizNo:bizType',
    payload_digest  VARCHAR(128) NOT NULL,
    status          VARCHAR(16)  NOT NULL COMMENT 'RECEIVED/SUCCESS/FAILED',
    transaction_no  VARCHAR(64)  NULL,
    last_error      VARCHAR(512) NULL,
    created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_message_id (tenant_id, message_id),
    KEY idx_business_key (tenant_id, business_key),
    KEY idx_status_created (tenant_id, status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
