package com.menko.building.bootstrap.integration.project;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.menko.building.bootstrap.integration.AbstractIntegrationTest;
import com.menko.building.presentation.rest.dto.request.AssignUserRequest;
import com.menko.building.presentation.rest.dto.request.CreateProjectRequest;
import com.menko.building.presentation.rest.dto.request.CreateUserRequest;
import com.menko.building.presentation.rest.dto.request.LoginRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProjectControllerIntegrationTest extends AbstractIntegrationTest {

    private static final String ADMIN_EMAIL    = "admin@menko-building.com";
    private static final String ADMIN_PASSWORD = "Admin@123";

    @Autowired MockMvc      mockMvc;
    @Autowired ObjectMapper objectMapper;

    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = loginAsAdmin();
    }

    // ===== Accès sans token =====

    @Test
    void listProjects_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/projects"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    // ===== Création projet =====

    @Test
    void createProject_withAdminToken_returns201() throws Exception {
        String projectName = "Chantier_" + UUID.randomUUID();

        mockMvc.perform(post("/api/v1/projects")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new CreateProjectRequest(projectName, "Client SA", "Dakar", null, null, null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value(projectName))
                .andExpect(jsonPath("$.data.projectNumber").isNotEmpty());
    }

    // ===== RBAC — CHEF_CHANTIER ne peut pas créer =====

    @Test
    @WithMockUser(username = "99", authorities = {"ROLE_CHEF_CHANTIER", "PROJECT_READ"})
    void createProject_chefChantier_returns403() throws Exception {
        mockMvc.perform(post("/api/v1/projects")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new CreateProjectRequest("Test Project", "Client SA", null, null, null, null))))
                .andExpect(status().isForbidden());
    }

    // ===== RBAC — CHEF_CHANTIER ne peut pas supprimer =====

    @Test
    @WithMockUser(username = "99", authorities = {"ROLE_CHEF_CHANTIER", "PROJECT_READ"})
    void deleteProject_chefChantier_returns403() throws Exception {
        mockMvc.perform(delete("/api/v1/projects/1"))
                .andExpect(status().isForbidden());
    }

    // ===== Isolation projet — CHEF_CHANTIER ne voit que ses projets affectés =====

    @Test
    void projectIsolation_chefChantierSeesOnlyAssignedProjects() throws Exception {
        String chefEmail    = "chef_iso_" + UUID.randomUUID() + "@menko.com";
        String chefPassword = "ChefPass@1";

        Long chefId  = createUserAndGetId(chefEmail, chefPassword, "CHEF_CHANTIER");
        Long projA   = createProjectAndGetId("Projet Alpha " + UUID.randomUUID());
        Long projB   = createProjectAndGetId("Projet Beta "  + UUID.randomUUID());

        // Affecter le chef uniquement au projet B
        mockMvc.perform(post("/api/v1/projects/" + projB + "/assign")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AssignUserRequest(chefId))))
                .andExpect(status().isOk());

        String chefToken = loginAndGetToken(chefEmail, chefPassword);

        MvcResult result = mockMvc.perform(get("/api/v1/projects")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + chefToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        assertThat(data.path("totalElements").asLong()).isEqualTo(1L);
        assertThat(data.path("content").get(0).path("id").asLong()).isEqualTo(projB);
    }

    // ===== Isolation projet — accès à un projet non affecté → 403 =====

    @Test
    void getProject_chefNotAssigned_returns403() throws Exception {
        String chefEmail    = "chef_noaccess_" + UUID.randomUUID() + "@menko.com";
        String chefPassword = "ChefPass@1";

        createUserAndGetId(chefEmail, chefPassword, "CHEF_CHANTIER");
        Long projectId = createProjectAndGetId("Projet Interdit " + UUID.randomUUID());

        String chefToken = loginAndGetToken(chefEmail, chefPassword);

        mockMvc.perform(get("/api/v1/projects/" + projectId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + chefToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("ACCESS_DENIED"));
    }

    // ===== Helpers =====

    private String loginAsAdmin() throws Exception {
        return loginAndGetToken(ADMIN_EMAIL, ADMIN_PASSWORD);
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }

    private Long createUserAndGetId(String email, String password, String role) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new CreateUserRequest(email, password, "Chef", "Test", role))))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("id").asLong();
    }

    private Long createProjectAndGetId(String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/projects")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new CreateProjectRequest(name, "Client Test", "Dakar", null, null, null))))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("id").asLong();
    }
}
