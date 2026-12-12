package com.smartpos.tenant.service;

import com.smartpos.tenant.dto.request.CreateTenantRequest;
import com.smartpos.tenant.dto.request.UpdateTenantRequest;
import com.smartpos.tenant.dto.response.TenantResponse;
import com.smartpos.tenant.entity.TenantEntity;
import com.smartpos.common.exception.DuplicateResourceException;
import com.smartpos.common.exception.ResourceNotFoundException;
import com.smartpos.tenant.entity.TenantStatus;
import com.smartpos.tenant.repository.TenantRepository;
import com.smartpos.tenant.service.impl.TenantServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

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
        TenantEntity saved = new TenantEntity();
        saved.setId(UUID.randomUUID());
        saved.setName(request.name());
        saved.setSlug(request.slug());
        saved.setEmail(request.email());
        saved.setPhone(request.phone());

        when(tenantRepository.saveAndFlush(any(TenantEntity.class))).thenReturn(saved);

        assertEquals("acme", tenantService.create(request).slug());
        verify(tenantRepository).saveAndFlush(any(TenantEntity.class));
    }

    @Test
    void createRejectsDuplicateSlug() {
        CreateTenantRequest request = new CreateTenantRequest(
                "Acme", "acme", "admin@acme.example", null, null);
        when(tenantRepository.existsBySlug("acme")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> tenantService.create(request));
    }

    @Test
    void createRejectsDuplicateEmail() {
        CreateTenantRequest request = new CreateTenantRequest(
                "Acme", "acme", "admin@acme.example", null, null);
        when(tenantRepository.existsByEmail("admin@acme.example")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> tenantService.create(request));
        verify(tenantRepository, never()).saveAndFlush(any());
    }

    @Test
    void createTranslatesDatabaseConstraintViolationToDuplicate() {
        CreateTenantRequest request = new CreateTenantRequest(
                "Acme", "acme", "admin@acme.example", null, null);
        when(tenantRepository.saveAndFlush(any(TenantEntity.class)))
                .thenThrow(new DataIntegrityViolationException("uk_tenants_slug"));

        assertThrows(DuplicateResourceException.class, () -> tenantService.create(request));
    }

    @Test
    void findByIdRejectsMissingTenant() {
        UUID id = UUID.randomUUID();
        when(tenantRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> tenantService.findById(id));
    }

    @Test
    void createNormalizesInputBeforeCheckingAndSaving() {
        CreateTenantRequest request = new CreateTenantRequest(
                "  Acme  ", "ACME", "  Admin@Acme.Example ", "   ", null);
        when(tenantRepository.saveAndFlush(any(TenantEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TenantResponse response = tenantService.create(request);

        assertEquals("Acme", response.name());
        assertEquals("acme", response.slug());
        assertEquals("admin@acme.example", response.email());
        assertNull(response.phone());
        verify(tenantRepository).existsBySlug("acme");
        verify(tenantRepository).existsByEmail("admin@acme.example");
    }

    @Test
    void updateRejectsEmailOwnedByAnotherTenantIgnoringCase() {
        UUID id = UUID.randomUUID();
        when(tenantRepository.findById(id)).thenReturn(Optional.of(new TenantEntity()));
        when(tenantRepository.existsByEmailAndIdNot("admin@acme.example", id)).thenReturn(true);
        UpdateTenantRequest request = new UpdateTenantRequest(
                "Acme", "acme", "Admin@Acme.Example", null, TenantStatus.ACTIVE);

        assertThrows(DuplicateResourceException.class, () -> tenantService.update(id, request));
    }
}
