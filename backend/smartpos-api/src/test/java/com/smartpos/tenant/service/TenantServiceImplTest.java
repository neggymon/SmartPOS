package com.smartpos.tenant.service;

import com.smartpos.common.exception.InvalidStatusTransitionException;
import com.smartpos.common.response.PageResponse;
import com.smartpos.tenant.dto.request.ChangeTenantStatusRequest;
import com.smartpos.tenant.dto.request.CreateTenantRequest;
import com.smartpos.tenant.dto.request.UpdateTenantRequest;
import com.smartpos.tenant.dto.response.TenantResponse;
import com.smartpos.tenant.entity.TenantEntity;
import com.smartpos.common.exception.DuplicateResourceException;
import com.smartpos.common.exception.ResourceNotFoundException;
import com.smartpos.tenant.entity.TenantStatus;
import com.smartpos.tenant.entity.TenantStatusHistoryEntity;
import com.smartpos.tenant.mapper.TenantMapper;
import com.smartpos.tenant.repository.TenantRepository;
import com.smartpos.tenant.repository.TenantStatusHistoryRepository;
import com.smartpos.tenant.service.impl.TenantServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TenantServiceImplTest {

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private TenantStatusHistoryRepository statusHistoryRepository;

    private TenantServiceImpl tenantService;

    @BeforeEach
    void setUp() {
        tenantService = new TenantServiceImpl(tenantRepository, statusHistoryRepository, new TenantMapper());
    }

    @Test
    void createTenant() {
        CreateTenantRequest request = new CreateTenantRequest(
                "Acme", "acme", "admin@acme.example", "123");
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
                "Acme", "acme", "admin@acme.example", null);
        when(tenantRepository.existsBySlug("acme")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> tenantService.create(request));
    }

    @Test
    void createRejectsDuplicateEmail() {
        CreateTenantRequest request = new CreateTenantRequest(
                "Acme", "acme", "admin@acme.example", null);
        when(tenantRepository.existsByEmail("admin@acme.example")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> tenantService.create(request));
        verify(tenantRepository, never()).saveAndFlush(any());
    }

    @Test
    void createTranslatesDatabaseConstraintViolationToDuplicate() {
        CreateTenantRequest request = new CreateTenantRequest(
                "Acme", "acme", "admin@acme.example", null);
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
                "  Acme  ", "ACME", "  Admin@Acme.Example ", "   ");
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
                "Acme", "Admin@Acme.Example", null);

        assertThrows(DuplicateResourceException.class, () -> tenantService.update(id, request));
    }

    @Test
    void createAlwaysStartsActive() {
        when(tenantRepository.saveAndFlush(any(TenantEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        tenantService.create(new CreateTenantRequest("Acme", "acme", "admin@acme.example", null));

        ArgumentCaptor<TenantEntity> captor = ArgumentCaptor.forClass(TenantEntity.class);
        verify(tenantRepository).saveAndFlush(captor.capture());
        assertEquals(TenantStatus.ACTIVE, captor.getValue().getStatus());
    }

    @Test
    void updateKeepsSlugAndStatus() {
        UUID id = UUID.randomUUID();
        TenantEntity existing = new TenantEntity();
        existing.setSlug("acme");
        existing.setStatus(TenantStatus.SUSPENDED);
        when(tenantRepository.findById(id)).thenReturn(Optional.of(existing));
        when(tenantRepository.saveAndFlush(any(TenantEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TenantResponse response = tenantService.update(id,
                new UpdateTenantRequest("New Name", "new@acme.example", null));

        assertEquals("acme", response.slug());
        assertEquals(TenantStatus.SUSPENDED, response.status());
        assertEquals("New Name", response.name());
    }

    @Test
    void changeStatusRecordsHistory() {
        UUID id = UUID.randomUUID();
        TenantEntity tenant = new TenantEntity();
        tenant.setId(id);
        tenant.setStatus(TenantStatus.ACTIVE);
        when(tenantRepository.findById(id)).thenReturn(Optional.of(tenant));
        when(tenantRepository.saveAndFlush(any(TenantEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TenantResponse response = tenantService.changeStatus(id,
                new ChangeTenantStatusRequest(TenantStatus.SUSPENDED, " Unpaid invoice "), "tenant-admin");

        assertEquals(TenantStatus.SUSPENDED, response.status());
        ArgumentCaptor<TenantStatusHistoryEntity> captor =
                ArgumentCaptor.forClass(TenantStatusHistoryEntity.class);
        verify(statusHistoryRepository).save(captor.capture());
        assertEquals(TenantStatus.ACTIVE, captor.getValue().getFromStatus());
        assertEquals(TenantStatus.SUSPENDED, captor.getValue().getToStatus());
        assertEquals("Unpaid invoice", captor.getValue().getReason());
        assertEquals("tenant-admin", captor.getValue().getChangedBy());
    }

    @Test
    void changeStatusRejectsInvalidTransition() {
        UUID id = UUID.randomUUID();
        TenantEntity tenant = new TenantEntity();
        tenant.setStatus(TenantStatus.SUSPENDED);
        when(tenantRepository.findById(id)).thenReturn(Optional.of(tenant));

        assertThrows(InvalidStatusTransitionException.class, () -> tenantService.changeStatus(id,
                new ChangeTenantStatusRequest(TenantStatus.INACTIVE, "Try to bypass"), "tenant-admin"));

        verify(tenantRepository, never()).saveAndFlush(any());
        verify(statusHistoryRepository, never()).save(any());
    }

    @Test
    void changeStatusToSameStatusIsANoOp() {
        UUID id = UUID.randomUUID();
        TenantEntity tenant = new TenantEntity();
        tenant.setStatus(TenantStatus.ACTIVE);
        when(tenantRepository.findById(id)).thenReturn(Optional.of(tenant));

        TenantResponse response = tenantService.changeStatus(id,
                new ChangeTenantStatusRequest(TenantStatus.ACTIVE, "Retry"), "tenant-admin");

        assertEquals(TenantStatus.ACTIVE, response.status());
        verify(tenantRepository, never()).saveAndFlush(any());
        verify(statusHistoryRepository, never()).save(any());
    }

    @Test
    void changeStatusRejectsMissingTenant() {
        UUID id = UUID.randomUUID();
        when(tenantRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> tenantService.changeStatus(id,
                new ChangeTenantStatusRequest(TenantStatus.INACTIVE, "Closed"), "tenant-admin"));
    }

    @Test
    void findAllClampsPageAndSizeAndUsesStableSort() {
        when(tenantRepository.findAll(any(Pageable.class))).thenReturn(Page.empty());

        tenantService.findAll(-5, 1000);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(tenantRepository).findAll(captor.capture());
        assertEquals(0, captor.getValue().getPageNumber());
        assertEquals(100, captor.getValue().getPageSize());
        assertEquals(Sort.by("name", "id"), captor.getValue().getSort());
    }

    @Test
    void findAllRaisesZeroSizeToOne() {
        when(tenantRepository.findAll(any(Pageable.class))).thenReturn(Page.empty());

        tenantService.findAll(0, 0);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(tenantRepository).findAll(captor.capture());
        assertEquals(1, captor.getValue().getPageSize());
    }

    @Test
    void findAllMapsEntitiesToResponses() {
        TenantEntity tenant = new TenantEntity();
        tenant.setId(UUID.randomUUID());
        tenant.setName("Acme");
        tenant.setSlug("acme");
        tenant.setEmail("admin@acme.example");
        tenant.setStatus(TenantStatus.ACTIVE);
        when(tenantRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(tenant), PageRequest.of(0, 20), 1));

        PageResponse<TenantResponse> response = tenantService.findAll(0, 20);

        assertEquals(1, response.totalElements());
        assertEquals(1, response.totalPages());
        assertEquals("acme", response.content().get(0).slug());
    }
}
