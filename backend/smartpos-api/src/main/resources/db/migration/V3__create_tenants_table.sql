ALTER TABLE tenants
    RENAME COLUMN business_name TO name;

ALTER TABLE tenants
    DROP COLUMN currency,
    DROP COLUMN timezone;

ALTER TABLE tenants
    ADD COLUMN slug VARCHAR(100),
    ADD COLUMN email VARCHAR(150),
    ADD COLUMN phone VARCHAR(30);

UPDATE tenants
SET slug = 'tenant-' || id,
    email = 'tenant-' || id || '@placeholder.local';

ALTER TABLE tenants
    ALTER COLUMN slug SET NOT NULL,
    ALTER COLUMN email SET NOT NULL;

ALTER TABLE tenants
    ADD CONSTRAINT uk_tenants_slug UNIQUE (slug),
    ADD CONSTRAINT uk_tenants_email UNIQUE (email);

ALTER TABLE tenants
    DROP CONSTRAINT chk_tenant_status;

ALTER TABLE tenants
    ADD CONSTRAINT chk_tenants_status
        CHECK (status IN ('ACTIVE', 'INACTIVE', 'SUSPENDED'));

