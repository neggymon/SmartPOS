package com.smartpos.tenant.service.impl;

import com.smartpos.common.exception.InvalidStatusTransitionException;
import com.smartpos.common.response.PageResponse;
import com.smartpos.tenant.dto.request.ChangeTenantStatusRequest;
import com.smartpos.tenant.dto.request.CreateTenantRequest;
import com.smartpos.tenant.dto.response.TenantResponse;
import com.smartpos.tenant.dto.request.UpdateTenantRequest;
import com.smartpos.tenant.entity.TenantEntity;
import com.smartpos.tenant.entity.TenantStatus;
import com.smartpos.common.exception.DuplicateResourceException;
import com.smartpos.common.exception.ResourceNotFoundException;
import com.smartpos.tenant.entity.TenantStatusHistoryEntity;
import com.smartpos.tenant.mapper.TenantMapper;
import com.smartpos.tenant.repository.TenantRepository;
import com.smartpos.tenant.repository.TenantStatusHistoryRepository;
import com.smartpos.tenant.service.TenantService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class TenantServiceImpl implements TenantService {

    private final TenantRepository tenantRepository;
    private final TenantStatusHistoryRepository statusHistoryRepository;
    private final TenantMapper tenantMapper;

    private static final int MAX_PAGE_SIZE = 100;

    public TenantServiceImpl(TenantRepository tenantRepository,
                             TenantStatusHistoryRepository statusHistoryRepository,
                             TenantMapper tenantMapper) {
        this.tenantRepository = tenantRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.tenantMapper = tenantMapper;
    }

    @Override
    @Transactional
    public TenantResponse create(CreateTenantRequest request) {
        String slug = normalizeSlug(request.slug());
        String email = normalizeEmail(request.email());
        validateUniqueCreate(slug, email);

        TenantEntity tenant = new TenantEntity();
        tenant.setName(request.name().trim());
        tenant.setSlug(slug);
        tenant.setEmail(email);
        tenant.setPhone(normalizePhone(request.phone()));
        tenant.setStatus(TenantStatus.ACTIVE);

        try {
            return toResponse(tenantRepository.saveAndFlush(tenant));
        } catch (DataIntegrityViolationException ex) {
            // Lost a race with a concurrent request: the DB unique constraint is the real guard.
            throw new DuplicateResourceException("Tenant slug or email already exists");
        }
    }

    @Override
    public PageResponse<TenantResponse> findAll(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.clamp(size, 1, MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by("name", "id"));
        return PageResponse.from(tenantRepository.findAll(pageable).map(this::toResponse));
    }

    @Override
    public TenantResponse findById(UUID id) {
        return toResponse(findTenant(id));
    }

    @Override
    @Transactional
    public TenantResponse update(UUID id, UpdateTenantRequest request) {
        TenantEntity tenantEntity = findTenant(id);
        String email = normalizeEmail(request.email());

        if (tenantRepository.existsByEmailAndIdNot(email, id)) {
            throw new DuplicateResourceException("Tenant email already exists: " + email);
        }

        tenantEntity.setName(request.name().trim());
        tenantEntity.setEmail(email);
        tenantEntity.setPhone(normalizePhone(request.phone()));

        try {
            return toResponse(tenantRepository.saveAndFlush(tenantEntity));
        } catch (DataIntegrityViolationException ex) {
            // Lost a race with a concurrent request: the DB unique constraint is the real guard.
            throw new DuplicateResourceException("Tenant slug or email already exists");
        }
    }

    @Override
    @Transactional
    public TenantResponse changeStatus(UUID id, ChangeTenantStatusRequest request, String changedBy) {
        TenantEntity tenant = findTenant(id);
        TenantStatus from = tenant.getStatus();
        TenantStatus to = request.status();

        if (from == to) {
            return toResponse(tenant); // idempotent: a retry succeeds without a new history row
        }
        if (!from.canTransitionTo(to)) {
            throw new InvalidStatusTransitionException(
                    "Cannot change tenant status from " + from + " to " + to);
        }

        tenant.setStatus(to);
        TenantEntity saved = tenantRepository.saveAndFlush(tenant);

        TenantStatusHistoryEntity history = new TenantStatusHistoryEntity();
        history.setTenantId(saved.getId());
        history.setFromStatus(from);
        history.setToStatus(to);
        history.setReason(request.reason().trim());
        history.setChangedBy(changedBy);
        statusHistoryRepository.save(history);

        return toResponse(saved);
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

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String normalizeSlug(String slug) {
        return slug.trim().toLowerCase(Locale.ROOT);
    }

    private static String normalizePhone(String phone) {
        return (phone == null || phone.isBlank()) ? null : phone.trim();
    }

    private TenantResponse toResponse(TenantEntity tenantEntity) {
        return new TenantResponse(
                tenantEntity.getId(),
                tenantEntity.getName(),
                tenantEntity.getSlug(),
                tenantEntity.getEmail(),
                tenantEntity.getPhone(),
                tenantEntity.getStatus(),
                tenantEntity.getCreatedAt(),
                tenantEntity.getUpdatedAt()
        );
    }
}
