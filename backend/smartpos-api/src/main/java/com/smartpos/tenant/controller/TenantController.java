package com.smartpos.tenant.controller;

import com.smartpos.common.response.PageResponse;
import com.smartpos.tenant.dto.request.ChangeTenantStatusRequest;
import com.smartpos.tenant.dto.request.CreateTenantRequest;
import com.smartpos.tenant.dto.request.UpdateTenantRequest;
import com.smartpos.tenant.dto.response.TenantResponse;
import com.smartpos.tenant.service.TenantService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.UUID;

@RestController
@RequestMapping("/api/tenants")
public class TenantController {

    private final TenantService tenantService;

    public TenantController(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    @PostMapping
    public ResponseEntity<TenantResponse> create(@Valid @RequestBody CreateTenantRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tenantService.create(request));
    }

    @GetMapping
    public PageResponse<TenantResponse> findAll(@RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return tenantService.findAll(page, size);
    }

    @GetMapping("/{id}")
    public TenantResponse findById(@PathVariable UUID id) {
        return tenantService.findById(id);
    }

    @PutMapping("/{id}")
    public TenantResponse update(@PathVariable UUID id,
                                 @Valid @RequestBody UpdateTenantRequest request) {
        return tenantService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public TenantResponse changeStatus(@PathVariable UUID id,
                                       @Valid @RequestBody ChangeTenantStatusRequest request,
                                       Principal principal) {
        return tenantService.changeStatus(id, request, principal.getName());
    }

}
