ALTER TABLE tenants
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

CREATE TABLE tenant_status_history (
    id          UUID PRIMARY KEY,
    tenant_id   UUID         NOT NULL,
    from_status VARCHAR(20)  NOT NULL,
    to_status   VARCHAR(20)  NOT NULL,
    reason      VARCHAR(500) NOT NULL,
    changed_by  VARCHAR(100) NOT NULL,
    changed_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_tenant_status_history_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants (id) ON DELETE RESTRICT,
    CONSTRAINT chk_tenant_status_history_from
        CHECK (from_status IN ('ACTIVE', 'INACTIVE', 'SUSPENDED')),
    CONSTRAINT chk_tenant_status_history_to
        CHECK (to_status IN ('ACTIVE', 'INACTIVE', 'SUSPENDED')),
    CONSTRAINT chk_tenant_status_history_changed
        CHECK (from_status <> to_status)
);

CREATE INDEX idx_tenant_status_history_tenant_changed
    ON tenant_status_history (tenant_id, changed_at DESC);