package com.menko.building.bootstrap.integration.user;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.menko.building.bootstrap.integration.AbstractIntegrationTest;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class UserControllerIntegrationTest extends AbstractIntegrationTest {

    private static final String ADMIN_EMAIL    = "admin@menko-building.com";
    private static final String ADMIN_PASSWORD = "Admin@123";

    @Autowired MockMvc      mockMvc;
    @Autowired ObjectMapper objectMapper;

    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = loginAsAdmin();
    }

    // ===== GET /me =====

    @Test
    void getMe_withValidAdminToken_returns200() throws Exception {
        mockMvc.perform(get("/api/v1/users/me")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value(ADMIN_EMAIL))
                .andExpect(jsonPath("$.data.role").value("ADMIN"))
                .andExpect(jsonPath("$.data.active").value(true));
    }

    @Test
    void getMe_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized());
    }

    // ===== GET /users (liste paginée) =====

    @Test
    void listUsers_withAdminToken_returns200Paginated() throws Exception {
        mockMvc.perform(get("/api/v1/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.totalElements").isNumber());
    }

    @Test
    @WithMockUser(username = "999", authorities = {"PROJECT_READ", "PLANNING_READ"})
    void listUsers_withoutUserManagePermission_returns403() throws Exception {
        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }

    // ===== POST /users (création) =====

    @Test
    void createUser_withAdminToken_returns201() throws Exception {
        String uniqueEmail = "user_" + UUID.randomUUID() + "@menko.com";
        CreateUserRequest request = new CreateUserRequest(
                uniqueEmail, "Test@1234", "Jean", "Dupont", "CHEF_CHANTIER"
        );

        mockMvc.perform(post("/api/v1/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value(uniqueEmail))
                .andExpect(jsonPath("$.data.role").value("CHEF_CHANTIER"))
                .andExpect(jsonPath("$.data.active").value(true));
    }

    @Test
    void createUser_withDuplicateEmail_returns409() throws Exception {
        CreateUserRequest request = new CreateUserRequest(
                ADMIN_EMAIL, "Test@1234", "Jean", "Dupont", "CHEF_CHANTIER"
        );

        mockMvc.perform(post("/api/v1/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("EMAIL_ALREADY_EXISTS"));
    }

    @Test
    void createUser_withInvalidPassword_returns400() throws Exception {
        CreateUserRequest request = new CreateUserRequest(
                "test@menko.com", "weak", "Jean", "Dupont", "CHEF_CHANTIER"
        );

        mockMvc.perform(post("/api/v1/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @WithMockUser(username = "999", authorities = {"PROJECT_READ"})
    void createUser_withoutUserManagePermission_returns403() throws Exception {
        CreateUserRequest request = new CreateUserRequest(
                "new@menko.com", "Test@1234", "Jean", "Dupont", "CHEF_CHANTIER"
        );

        mockMvc.perform(post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    // ===== DELETE /users/{id} (désactivation) =====

    @Test
    void deactivateUser_withAdminToken_returns204() throws Exception {
        // Créer un utilisateur cible
        String uniqueEmail = "todelete_" + UUID.randomUUID() + "@menko.com";
        Long userId = createUserAndGetId(uniqueEmail);

        mockMvc.perform(delete("/api/v1/users/" + userId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    // ===== Helpers =====

    private String loginAsAdmin() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest(ADMIN_EMAIL, ADMIN_PASSWORD))))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        return data.path("accessToken").asText();
    }

    private Long createUserAndGetId(String email) throws Exception {
        CreateUserRequest request = new CreateUserRequest(
                email, "Test@1234", "Jean", "Dupont", "CHEF_CHANTIER"
        );
        MvcResult result = mockMvc.perform(post("/api/v1/users")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode data = objectMapper.readTree(result.getResponse().getContentAsString()).path("data");
        return data.path("id").asLong();
    }
}
