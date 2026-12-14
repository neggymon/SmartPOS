package com.smartpos.tenant.controller;

import com.smartpos.tenant.dto.request.CreateTenantRequest;
import com.smartpos.tenant.dto.response.TenantResponse;
import com.smartpos.common.exception.GlobalExceptionHandler;
import com.smartpos.tenant.service.TenantService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
}
