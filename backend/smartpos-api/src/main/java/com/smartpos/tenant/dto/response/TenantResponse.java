package com.smartpos.tenant.dto.response;

import com.smartpos.tenant.entity.TenantStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record TenantResponse(
        UUID id,
        String name,
        String slug,
        String email,
        String phone,
        TenantStatus status,
        LocalDateTime createdDate,
        LocalDateTime updateDate
) {
}
