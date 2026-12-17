package com.smartpos.tenant.service;

import com.smartpos.tenant.dto.request.ChangeTenantStatusRequest;
import com.smartpos.tenant.dto.request.CreateTenantRequest;
import com.smartpos.tenant.dto.response.TenantResponse;
import com.smartpos.tenant.dto.request.UpdateTenantRequest;

import java.util.List;
import java.util.UUID;

public interface TenantService {
    TenantResponse create(CreateTenantRequest request);

    List<TenantResponse> findAll();

    TenantResponse findById(UUID id);

    TenantResponse update(UUID id, UpdateTenantRequest request);

    TenantResponse changeStatus(UUID id, ChangeTenantStatusRequest request, String changedBy);
}
