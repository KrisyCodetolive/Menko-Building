package com.menko.building.bootstrap.integration.intervenant;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.menko.building.bootstrap.integration.AbstractIntegrationTest;
import com.menko.building.presentation.rest.dto.request.CreateIntervenantRequest;
import com.menko.building.presentation.rest.dto.request.CreateProjectRequest;
import com.menko.building.presentation.rest.dto.request.LoginRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class IntervenantControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc      mockMvc;
    @Autowired ObjectMapper objectMapper;

    private String adminToken;
    private Long   projectId;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = loginAsAdmin();
        projectId  = createProject("Projet Intervenant " + UUID.randomUUID());
    }

    @Test
    void listIntervenants_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/intervenants"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listIntervenants_missingPermission_returns403() throws Exception {
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/intervenants")
                .with(user("99").authorities(
                        new SimpleGrantedAuthority("ROLE_DIRECTION"),
                        new SimpleGrantedAuthority("PROJECT_READ"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void createIntervenant_withAdmin_returns201() throws Exception {
        CreateIntervenantRequest req = new CreateIntervenantRequest(
                "Jean", "Dupont", "CHEF_CHANTIER", "BTP Corp",
                "jean.dupont@btp.com", "+221776543210");

        mockMvc.perform(post("/api/v1/projects/" + projectId + "/intervenants")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.firstName").value("Jean"))
                .andExpect(jsonPath("$.data.lastName").value("Dupont"))
                .andExpect(jsonPath("$.data.role").value("CHEF_CHANTIER"));
    }

    @Test
    void getIntervenant_afterCreate_returns200() throws Exception {
        Long intervenantId = createIntervenant(projectId, "Marie", "Diallo");

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/intervenants/" + intervenantId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.firstName").value("Marie"))
                .andExpect(jsonPath("$.data.lastName").value("Diallo"));
    }

    @Test
    void listIntervenants_afterCreate_returnsNonEmptyList() throws Exception {
        createIntervenant(projectId, "Mamadou", "Fall");

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/intervenants")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    void deleteIntervenant_returns204() throws Exception {
        Long intervenantId = createIntervenant(projectId, "Fatou", "Ndiaye");

        mockMvc.perform(delete("/api/v1/projects/" + projectId + "/intervenants/" + intervenantId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void getIntervenant_notFound_returns404() throws Exception {
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/intervenants/999999")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNotFound());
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

    private Long createProject(String name) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/v1/projects")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new CreateProjectRequest(name, "Client Test", "Dakar", null, null, null))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString())
                .path("data").path("id").asLong();
    }

    private Long createIntervenant(Long pId, String firstName, String lastName) throws Exception {
        CreateIntervenantRequest req = new CreateIntervenantRequest(
                firstName, lastName, "CONTROLEUR_TECHNIQUE", "Cabinet Audit", null, null);
        MvcResult r = mockMvc.perform(post("/api/v1/projects/" + pId + "/intervenants")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString())
                .path("data").path("id").asLong();
    }
}
