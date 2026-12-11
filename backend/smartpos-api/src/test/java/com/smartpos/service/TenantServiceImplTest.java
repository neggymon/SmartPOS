package com.smartpos.service;

import com.smartpos.dto.CreateTenantRequest;
import com.smartpos.entity.Tenant;
import com.smartpos.exception.DuplicateResourceException;
import com.smartpos.exception.ResourceNotFoundException;
import com.smartpos.repository.TenantRepository;
import com.smartpos.service.impl.TenantServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantServiceImplTest {

    @Mock
    private TenantRepository tenantRepository;

    private TenantServiceImpl tenantService;

    @BeforeEach
    void setUp() {
        tenantService = new TenantServiceImpl(tenantRepository);
    }

    @Test
    void createTenant() {
        CreateTenantRequest request = new CreateTenantRequest(
                "Acme", "acme", "admin@acme.example", "123", null);
        Tenant saved = new Tenant();
        saved.setId(UUID.randomUUID());
        saved.setName(request.name());
        saved.setSlug(request.slug());
        saved.setEmail(request.email());
        saved.setPhoneNumber(request.phone());

        when(tenantRepository.save(any(Tenant.class))).thenReturn(saved);

        assertEquals("acme", tenantService.create(request).slug());
        verify(tenantRepository).save(any(Tenant.class));
    }

    @Test
    void createRejectsDuplicateSlug() {
        CreateTenantRequest request = new CreateTenantRequest(
                "Acme", "acme", "admin@acme.example", null, null);
        when(tenantRepository.existsBySlug("acme")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> tenantService.create(request));
    }

    @Test
    void findByIdRejectsMissingTenant() {
        UUID id = UUID.randomUUID();
        when(tenantRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> tenantService.findById(id));
    }
}
