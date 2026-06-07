package com.menko.building.bootstrap.integration.webhook;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.menko.building.bootstrap.integration.AbstractIntegrationTest;
import com.menko.building.presentation.rest.dto.request.CreateWebhookRequest;
import com.menko.building.presentation.rest.dto.request.LoginRequest;
import com.menko.building.presentation.rest.dto.request.UpdateWebhookRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class WebhookControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc      mockMvc;
    @Autowired ObjectMapper objectMapper;

    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = loginAsAdmin();
    }

    @Test
    void createWebhook_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/api/v1/webhooks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validCreateRequest())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createWebhook_withNonAdmin_returns403() throws Exception {
        mockMvc.perform(post("/api/v1/webhooks")
                .with(user("99").authorities(
                        new SimpleGrantedAuthority("ROLE_RESPONSABLE_PROJET"),
                        new SimpleGrantedAuthority("PROJECT_WRITE")))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validCreateRequest())))
                .andExpect(status().isForbidden());
    }

    @Test
    void createWebhook_withAdmin_returns201() throws Exception {
        mockMvc.perform(post("/api/v1/webhooks")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validCreateRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.active").value(true))
                .andExpect(jsonPath("$.data.url").value("https://example.com/webhook"));
    }

    @Test
    void getWebhook_afterCreate_returns200() throws Exception {
        Long id = createWebhook();

        mockMvc.perform(get("/api/v1/webhooks/" + id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(id))
                .andExpect(jsonPath("$.data.name").isNotEmpty());
    }

    @Test
    void getWebhook_notFound_returns404() throws Exception {
        mockMvc.perform(get("/api/v1/webhooks/999999")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void listWebhooks_withAdmin_returnsPaginatedResult() throws Exception {
        createWebhook();

        mockMvc.perform(get("/api/v1/webhooks")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    void updateWebhook_partialUpdate_returns200WithNewName() throws Exception {
        Long id = createWebhook();

        mockMvc.perform(put("/api/v1/webhooks/" + id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new UpdateWebhookRequest("Updated Webhook Name", null, null, null, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Updated Webhook Name"));
    }

    @Test
    void toggleWebhook_deactivate_returns200() throws Exception {
        Long id = createWebhook();

        mockMvc.perform(put("/api/v1/webhooks/" + id + "/toggle")
                .param("active", "false")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void deleteWebhook_returns200ThenNotFound() throws Exception {
        Long id = createWebhook();

        mockMvc.perform(delete("/api/v1/webhooks/" + id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/api/v1/webhooks/" + id)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void getDeliveries_emptyHistory_returnsPaginatedEmpty() throws Exception {
        Long id = createWebhook();

        mockMvc.perform(get("/api/v1/webhooks/" + id + "/deliveries")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    // ===== Helpers =====

    private String loginAsAdmin() throws Exception {
        MvcResult r = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new LoginRequest("admin@menko-building.com", "Admin@123"))))
                .andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }

    private CreateWebhookRequest validCreateRequest() {
        return new CreateWebhookRequest(
                "Test Webhook",
                "https://example.com/webhook",
                List.of("PROJECT_CREATED", "DOCUMENT_UPLOADED"),
                "supersecretkey1234");
    }

    private Long createWebhook() throws Exception {
        MvcResult r = mockMvc.perform(post("/api/v1/webhooks")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validCreateRequest())))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString())
                .path("data").path("id").asLong();
    }
}
