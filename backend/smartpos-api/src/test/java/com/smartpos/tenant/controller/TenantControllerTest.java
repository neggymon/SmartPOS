package com.smartpos.tenant.controller;

import com.smartpos.common.response.PageResponse;
import com.smartpos.tenant.dto.request.ChangeTenantStatusRequest;
import com.smartpos.tenant.dto.request.CreateTenantRequest;
import com.smartpos.tenant.dto.response.TenantResponse;
import com.smartpos.common.exception.GlobalExceptionHandler;
import com.smartpos.tenant.entity.TenantStatus;
import com.smartpos.tenant.service.TenantService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TenantControllerTest {

    @Mock
    private TenantService tenantService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TenantController(tenantService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void createReturns201() throws Exception {
        UUID id = UUID.randomUUID();
        when(tenantService.create(any(CreateTenantRequest.class)))
                .thenReturn(new TenantResponse(id, "Acme", "acme", "admin@acme.example", "123", null, null, null));

        mockMvc.perform(post("/api/tenants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Acme\",\"slug\":\"acme\",\"email\":\"admin@acme.example\",\"phone\":\"123\",\"status\":\"ACTIVE\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("acme"));
    }

    @Test
    void invalidSlugReturns400() throws Exception {
        mockMvc.perform(post("/api/tenants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Acme\",\"slug\":\"Invalid Slug\",\"email\":\"admin@acme.example\",\"status\":\"ACTIVE\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidUuidReturns400() throws Exception {
        mockMvc.perform(get("/api/tenants/not-a-uuid"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteIsNotSupported() throws Exception {
        mockMvc.perform(delete("/api/tenants/" + UUID.randomUUID()))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void changeStatusReturns200() throws Exception {
        UUID id = UUID.randomUUID();
        when(tenantService.changeStatus(eq(id), any(ChangeTenantStatusRequest.class), eq("tester")))
                .thenReturn(new TenantResponse(id, "Acme", "acme", "admin@acme.example", null,
                        TenantStatus.SUSPENDED, null, null));

        mockMvc.perform(patch("/api/tenants/" + id + "/status")
                        .principal(() -> "tester")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SUSPENDED\",\"reason\":\"Unpaid invoice\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"));
    }

    @Test
    void changeStatusWithoutReasonReturns400() throws Exception {
        mockMvc.perform(patch("/api/tenants/" + UUID.randomUUID() + "/status")
                        .principal(() -> "tester")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SUSPENDED\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void findAllReturnsPageWithDefaults() throws Exception {
        when(tenantService.findAll(0, 20)).thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0));

        mockMvc.perform(get("/api/tenants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void findAllPassesPageAndSizeParameters() throws Exception {
        when(tenantService.findAll(2, 5)).thenReturn(new PageResponse<>(List.of(), 2, 5, 0, 0));

        mockMvc.perform(get("/api/tenants").param("page", "2").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(2));
    }

    @Test
    void findAllWithNonNumericPageReturns400() throws Exception {
        mockMvc.perform(get("/api/tenants").param("page", "abc"))
                .andExpect(status().isBadRequest());
    }
}
