package com.smartpos.tenant.dto.request;

import com.smartpos.tenant.entity.TenantStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangeTenantStatusRequest(
        @NotNull TenantStatus status,
        @NotBlank @Size(max = 500) String reason
) {
}