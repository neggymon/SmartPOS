package com.smartpos.tenant.dto.response;

import com.smartpos.tenant.entity.TenantStatus;

import java.time.Instant;
import java.util.UUID;

public record TenantResponse(
        UUID id,
        String name,
        String slug,
        String email,
        String phone,
        TenantStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
