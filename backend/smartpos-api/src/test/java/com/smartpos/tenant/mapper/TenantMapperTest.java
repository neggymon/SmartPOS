package com.smartpos.tenant.mapper;

import com.smartpos.tenant.dto.response.TenantResponse;
import com.smartpos.tenant.entity.TenantEntity;
import com.smartpos.tenant.entity.TenantStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TenantMapperTest {

    private final TenantMapper mapper = new TenantMapper();

    @Test
    void mapsEveryFieldToTheResponse() {
        UUID id = UUID.randomUUID();
        Instant created = Instant.parse("2026-12-20T00:00:00Z");
        Instant updated = Instant.parse("2026-12-20T01:30:00Z");
        TenantEntity tenant = new TenantEntity();
        tenant.setId(id);
        tenant.setName("Santos Animal Bite Clinic");
        tenant.setSlug("santos-abc");
        tenant.setEmail("owner@santos.example");
        tenant.setPhone("09171234567");
        tenant.setStatus(TenantStatus.SUSPENDED);
        tenant.setCreatedAt(created);
        tenant.setUpdatedAt(updated);

        TenantResponse response = mapper.toResponse(tenant);

        assertEquals(id, response.id());
        assertEquals("Santos Animal Bite Clinic", response.name());
        assertEquals("santos-abc", response.slug());
        assertEquals("owner@santos.example", response.email());
        assertEquals("09171234567", response.phone());
        assertEquals(TenantStatus.SUSPENDED, response.status());
        assertEquals(created, response.createdAt());
        assertEquals(updated, response.updatedAt());
    }

    @Test
    void keepsMissingPhoneAsNull() {
        TenantEntity tenant = new TenantEntity();
        tenant.setName("No Phone");
        tenant.setPhone(null);

        assertNull(mapper.toResponse(tenant).phone());
    }
}