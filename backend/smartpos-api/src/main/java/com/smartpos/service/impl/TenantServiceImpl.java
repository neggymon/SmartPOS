package com.smartpos.service.impl;

import com.smartpos.dto.CreateTenantRequest;
import com.smartpos.dto.TenantResponse;
import com.smartpos.dto.UpdateTenantRequest;
import com.smartpos.entity.Tenant;
import com.smartpos.entity.TenantStatus;
import com.smartpos.exception.DuplicateResourceException;
import com.smartpos.exception.ResourceNotFoundException;
import com.smartpos.repository.TenantRepository;
import com.smartpos.service.TenantService;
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

        Tenant tenant = new Tenant();
        tenant.setName(request.name());
        tenant.setSlug(request.slug());
        tenant.setEmail(request.email());
        tenant.setPhoneNumber(request.phone());
        tenant.setStatus(request.status() == null ? TenantStatus.ACTIVE : request.status());

        return toResponse(tenantRepository.save(tenant));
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
        Tenant tenant = findTenant(id);

        if (tenantRepository.existsBySlugAndIdNot(request.slug(), id)) {
            throw new DuplicateResourceException("Tenant slug already exists: " + request.slug());
        }
        if (tenantRepository.existsByEmailAndIdNot(request.email(), id)) {
            throw new DuplicateResourceException("Tenant email already exists: " + request.email());
        }

        tenant.setName(request.name());
        tenant.setSlug(request.slug());
        tenant.setEmail(request.email());
        tenant.setPhoneNumber(request.phone());
        tenant.setStatus(request.status());

        return toResponse(tenantRepository.save(tenant));
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        tenantRepository.delete(findTenant(id));
    }

    private Tenant findTenant(UUID id) {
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

    private TenantResponse toResponse(Tenant tenant) {
        return new TenantResponse(
                tenant.getId(),
                tenant.getName(),
                tenant.getSlug(),
                tenant.getEmail(),
                tenant.getPhoneNumber(),
                tenant.getStatus(),
                tenant.getCreatedDate(),
                tenant.getUpdateDate()
        );
    }
}
