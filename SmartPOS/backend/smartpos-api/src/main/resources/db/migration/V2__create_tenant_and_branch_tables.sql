-- 1. TENANTS
CREATE TABLE tenants (
                         id UUID PRIMARY KEY,
                         business_name VARCHAR(150) NOT NULL,
                         status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
                         currency CHAR(3) NOT NULL,
                         timezone VARCHAR(64) NOT NULL,
                         created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                         updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                         CONSTRAINT chk_tenant_status
                             CHECK (status IN ('ACTIVE', 'SUSPENDED'))
);

-- 2. BRANCHES
CREATE TABLE branches (
                          id UUID PRIMARY KEY,
                          tenant_id UUID NOT NULL,
                          branch_code VARCHAR(50) NOT NULL,
                          branch_name VARCHAR(150) NOT NULL,
                          is_active BOOLEAN NOT NULL DEFAULT TRUE,
                          created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                          CONSTRAINT fk_branch_tenant
                              FOREIGN KEY (tenant_id)
                                  REFERENCES tenants(id)
                                  ON DELETE RESTRICT,

                          CONSTRAINT uq_branch_tenant_code
                              UNIQUE (tenant_id, branch_code)
);
