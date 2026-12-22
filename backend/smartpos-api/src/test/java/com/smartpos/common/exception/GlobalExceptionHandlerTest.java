package com.smartpos.common.exception;

import com.smartpos.tenant.controller.TenantController;
import com.smartpos.tenant.dto.request.ChangeTenantStatusRequest;
import com.smartpos.tenant.dto.request.CreateTenantRequest;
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

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

    private static final String VALID_BODY =
            "{\"name\":\"Acme\",\"slug\":\"acme\",\"email\":\"admin@acme.example\"}";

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
    void validationErrorListsEveryInvalidField() throws Exception {
        mockMvc.perform(post("/api/tenants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"slug\":\"Bad Slug\",\"email\":\"nope\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.length()").value(3))
                .andExpect(jsonPath("$.errors[*].field",
                        containsInAnyOrder("name", "slug", "email")));
    }

    @Test
    void malformedJsonReturnsProblemBody() throws Exception {
        mockMvc.perform(post("/api/tenants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void missingTenantReturns404() throws Exception {
        UUID id = UUID.randomUUID();
        when(tenantService.findById(id))
                .thenThrow(new ResourceNotFoundException("Tenant not found: " + id));

        mockMvc.perform(get("/api/tenants/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource not found"))
                .andExpect(jsonPath("$.detail").value("Tenant not found: " + id));
    }

    @Test
    void duplicateReturns409() throws Exception {
        when(tenantService.create(any(CreateTenantRequest.class)))
                .thenThrow(new DuplicateResourceException("Tenant slug already exists: acme"));

        mockMvc.perform(post("/api/tenants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Duplicate resource"));
    }

    @Test
    void invalidStatusTransitionReturns409() throws Exception {
        UUID id = UUID.randomUUID();
        when(tenantService.changeStatus(eq(id), any(ChangeTenantStatusRequest.class), eq("tester")))
                .thenThrow(new InvalidStatusTransitionException("Cannot change status"));

        mockMvc.perform(patch("/api/tenants/" + id + "/status")
                        .principal(() -> "tester")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"INACTIVE\",\"reason\":\"Test\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Invalid status change"));
    }

    @Test
    void unexpectedErrorHidesInternalDetails() throws Exception {
        UUID id = UUID.randomUUID();
        when(tenantService.findById(id)).thenThrow(new RuntimeException("secret internal detail"));

        mockMvc.perform(get("/api/tenants/" + id))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred."))
                .andExpect(content().string(not(containsString("secret"))));
    }
}