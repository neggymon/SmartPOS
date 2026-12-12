UPDATE tenants
SET email = lower(btrim(email)),
    slug  = lower(btrim(slug));

ALTER TABLE tenants
    ADD CONSTRAINT chk_tenants_email_normalized CHECK (email = lower(btrim(email))),
    ADD CONSTRAINT chk_tenants_slug_normalized  CHECK (slug  = lower(btrim(slug)));