package com.smartpos.repository;

import com.smartpos.entity.Tenant;
import com.smartpos.entity.TenantStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class TenantRepositoryTest {

    @Autowired
    private TenantRepository tenantRepository;

    @Test
    void savesAndFindsTenantBySlugAndEmail() {
        Tenant tenant = new Tenant();
        tenant.setName("Acme");
        tenant.setSlug("acme");
        tenant.setEmail("admin@acme.example");
        tenant.setPhoneNumber("123");
        tenant.setStatus(TenantStatus.ACTIVE);

        Tenant saved = tenantRepository.saveAndFlush(tenant);

        assertTrue(saved.getId() != null);
        assertEquals(saved.getId(), tenantRepository.findBySlug("acme").orElseThrow().getId());
        assertEquals(saved.getId(), tenantRepository.findByEmail("admin@acme.example").orElseThrow().getId());
    }
}
