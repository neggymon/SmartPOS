package com.smartpos.service;

import com.smartpos.dto.CreateTenantRequest;
import com.smartpos.dto.TenantResponse;
import com.smartpos.dto.UpdateTenantRequest;

import java.util.List;
import java.util.UUID;

public interface TenantService {
    TenantResponse create(CreateTenantRequest request);

    List<TenantResponse> findAll();

    TenantResponse findById(UUID id);

    TenantResponse update(UUID id, UpdateTenantRequest request);

    void delete(UUID id);
}
