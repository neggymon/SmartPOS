package com.smartpos.tenant.repository;

import com.smartpos.tenant.entity.TenantEntity;
import com.smartpos.tenant.entity.TenantStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class TenantRepositoryTest {

    @Autowired
    private TenantRepository tenantRepository;

    @Test
    void savesAndFindsTenantBySlugAndEmail() {
        TenantEntity tenantEntity = new TenantEntity();
        tenantEntity.setName("Acme");
        tenantEntity.setSlug("acme");
        tenantEntity.setEmail("admin@acme.example");
        tenantEntity.setPhone("123");
        tenantEntity.setStatus(TenantStatus.ACTIVE);

        TenantEntity saved = tenantRepository.saveAndFlush(tenantEntity);

        assertNotNull(saved.getId());
        assertEquals(saved.getId(), tenantRepository.findBySlug("acme").orElseThrow().getId());
        assertEquals(saved.getId(), tenantRepository.findByEmail("admin@acme.example").orElseThrow().getId());
    }

    @Test
    void setsAuditTimestampsOnInsert() {
        TenantEntity saved = tenantRepository.saveAndFlush(newTenant("audit-one", "audit1@example.com"));

        assertNotNull(saved.getCreatedAt());
        assertNotNull(saved.getUpdatedAt());
        assertEquals(saved.getCreatedAt(), saved.getUpdatedAt());
    }

    @Test
    void keepsCreatedAtAndMovesUpdatedAtOnUpdate() {
        TenantEntity saved = tenantRepository.saveAndFlush(newTenant("audit-two", "audit2@example.com"));
        Instant createdAt = saved.getCreatedAt();

        saved.setName("Renamed");
        TenantEntity updated = tenantRepository.saveAndFlush(saved);

        assertEquals(createdAt, updated.getCreatedAt());
        assertFalse(updated.getUpdatedAt().isBefore(createdAt));
    }

    @Test
    void databaseRejectsDuplicateSlug() {
        tenantRepository.saveAndFlush(newTenant("acme", "a@acme.example"));

        assertThrows(DataIntegrityViolationException.class,
                () -> tenantRepository.saveAndFlush(newTenant("acme", "b@acme.example")));
    }

    @Test
    void versionStartsAtZeroAndIncrementsOnUpdate() {
        TenantEntity saved = tenantRepository.saveAndFlush(newTenant("versioned", "v@example.com"));
        assertEquals(0L, saved.getVersion());

        saved.setName("Renamed");
        TenantEntity updated = tenantRepository.saveAndFlush(saved);

        assertEquals(1L, updated.getVersion());
    }

    private TenantEntity newTenant(String slug, String email) {
        TenantEntity t = new TenantEntity();
        t.setName("Acme");
        t.setSlug(slug);
        t.setEmail(email);
        t.setStatus(TenantStatus.ACTIVE);
        return t;
    }
}
