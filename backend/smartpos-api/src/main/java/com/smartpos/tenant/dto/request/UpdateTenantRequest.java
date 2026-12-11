package com.smartpos.tenant.dto.request;

import com.smartpos.tenant.entity.TenantStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateTenantRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 100)
        @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "must be a valid lowercase slug") String slug,
        @NotBlank @Email @Size(max = 150) String email,
        @Size(max = 30) String phone,
        @NotNull TenantStatus status
) {
}
