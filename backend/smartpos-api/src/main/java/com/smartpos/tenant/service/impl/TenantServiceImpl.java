package com.smartpos.tenant.service.impl;

import com.smartpos.tenant.dto.request.CreateTenantRequest;
import com.smartpos.tenant.dto.response.TenantResponse;
import com.smartpos.tenant.dto.request.UpdateTenantRequest;
import com.smartpos.tenant.entity.TenantEntity;
import com.smartpos.tenant.entity.TenantStatus;
import com.smartpos.common.exception.DuplicateResourceException;
import com.smartpos.common.exception.ResourceNotFoundException;
import com.smartpos.tenant.repository.TenantRepository;
import com.smartpos.tenant.service.TenantService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class TenantServiceImpl implements TenantService {

    private final TenantRepository tenantRepository;

    public TenantServiceImpl(TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
    }

    @Override
    @Transactional
    public TenantResponse create(CreateTenantRequest request) {
        validateUniqueCreate(request.slug(), request.email());

        TenantEntity tenant = new TenantEntity();
        tenant.setName(request.name());
        tenant.setSlug(request.slug());
        tenant.setEmail(request.email());
        tenant.setPhoneNumber(request.phone());
        tenant.setStatus(request.status() == null ? TenantStatus.ACTIVE : request.status());

        try {
            return toResponse(tenantRepository.saveAndFlush(tenant));
        } catch (DataIntegrityViolationException ex) {
            // Lost a race with a concurrent request: the DB unique constraint is the real guard.
            throw new DuplicateResourceException("Tenant slug or email already exists");
        }
    }

    @Override
    public List<TenantResponse> findAll() {
        return tenantRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public TenantResponse findById(UUID id) {
        return toResponse(findTenant(id));
    }

    @Override
    @Transactional
    public TenantResponse update(UUID id, UpdateTenantRequest request) {
        TenantEntity tenantEntity = findTenant(id);

        if (tenantRepository.existsBySlugAndIdNot(request.slug(), id)) {
            throw new DuplicateResourceException("Tenant slug already exists: " + request.slug());
        }
        if (tenantRepository.existsByEmailAndIdNot(request.email(), id)) {
            throw new DuplicateResourceException("Tenant email already exists: " + request.email());
        }

        tenantEntity.setName(request.name());
        tenantEntity.setSlug(request.slug());
        tenantEntity.setEmail(request.email());
        tenantEntity.setPhoneNumber(request.phone());
        tenantEntity.setStatus(request.status());

        try {
            return toResponse(tenantRepository.saveAndFlush(tenantEntity));
        } catch (DataIntegrityViolationException ex) {
            // Lost a race with a concurrent request: the DB unique constraint is the real guard.
            throw new DuplicateResourceException("Tenant slug or email already exists");
        }
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        tenantRepository.delete(findTenant(id));
    }

    private TenantEntity findTenant(UUID id) {
        return tenantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant not found: " + id));
    }

    private void validateUniqueCreate(String slug, String email) {
        if (tenantRepository.existsBySlug(slug)) {
            throw new DuplicateResourceException("Tenant slug already exists: " + slug);
        }
        if (tenantRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Tenant email already exists: " + email);
        }
    }

    private TenantResponse toResponse(TenantEntity tenantEntity) {
        return new TenantResponse(
                tenantEntity.getId(),
                tenantEntity.getName(),
                tenantEntity.getSlug(),
                tenantEntity.getEmail(),
                tenantEntity.getPhoneNumber(),
                tenantEntity.getStatus(),
                tenantEntity.getCreatedDate(),
                tenantEntity.getUpdateDate()
        );
    }
}
