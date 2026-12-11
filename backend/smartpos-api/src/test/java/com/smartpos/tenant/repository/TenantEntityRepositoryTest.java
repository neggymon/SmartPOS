package com.smartpos.tenant.repository;

import com.smartpos.tenant.entity.TenantEntity;
import com.smartpos.tenant.entity.TenantStatus;
import com.smartpos.tenant.repository.TenantRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class TenantEntityRepositoryTest {

    @Autowired
    private TenantRepository tenantRepository;

    @Test
    void savesAndFindsTenantBySlugAndEmail() {
        TenantEntity tenantEntity = new TenantEntity();
        tenantEntity.setName("Acme");
        tenantEntity.setSlug("acme");
        tenantEntity.setEmail("admin@acme.example");
        tenantEntity.setPhoneNumber("123");
        tenantEntity.setStatus(TenantStatus.ACTIVE);

        TenantEntity saved = tenantRepository.saveAndFlush(tenantEntity);

        assertTrue(saved.getId() != null);
        assertEquals(saved.getId(), tenantRepository.findBySlug("acme").orElseThrow().getId());
        assertEquals(saved.getId(), tenantRepository.findByEmail("admin@acme.example").orElseThrow().getId());
    }
}
