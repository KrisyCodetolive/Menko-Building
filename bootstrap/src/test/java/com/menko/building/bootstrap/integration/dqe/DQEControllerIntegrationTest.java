package com.menko.building.bootstrap.integration.dqe;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.menko.building.bootstrap.integration.AbstractIntegrationTest;
import com.menko.building.presentation.rest.dto.request.AddLigneRequest;
import com.menko.building.presentation.rest.dto.request.CreateDQERequest;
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

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DQEControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc      mockMvc;
    @Autowired ObjectMapper objectMapper;

    private String adminToken;
    private Long   projectId;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = loginAsAdmin();
        projectId  = createProject("Projet DQE " + UUID.randomUUID());
    }

    @Test
    void createDQE_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/api/v1/dqe")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateDQERequest(projectId, null))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createDQE_missingDQEWrite_returns403() throws Exception {
        mockMvc.perform(post("/api/v1/dqe")
                .with(user("99").authorities(
                        new SimpleGrantedAuthority("ROLE_CHEF_CHANTIER"),
                        new SimpleGrantedAuthority("DQE_READ")))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateDQERequest(projectId, null))))
                .andExpect(status().isForbidden());
    }

    @Test
    void createDQE_withAdmin_returns201WithVersionNumber1() throws Exception {
        mockMvc.perform(post("/api/v1/dqe")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new CreateDQERequest(projectId, "Version initiale"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.versionNumber").value(1))
                .andExpect(jsonPath("$.data.isCurrent").value(true))
                .andExpect(jsonPath("$.data.budgetTotal").value(0));
    }

    @Test
    void addLigne_recalculatesTotalBudget() throws Exception {
        Long versionId = createDQE(projectId);

        // quantite=10, prixUnitaire=500 → totalBudget += 5000
        MvcResult result = mockMvc.perform(post("/api/v1/dqe/" + versionId + "/lignes")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AddLigneRequest(
                        "REF-001", "Béton armé B25", BigDecimal.valueOf(10),
                        "M3", BigDecimal.valueOf(500), 1))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.coutTotal").value(5000))
                .andReturn();

        // Vérifier que le totalBudget de la version est mis à jour
        MvcResult versionResult = mockMvc.perform(get("/api/v1/dqe/" + versionId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode version = objectMapper.readTree(versionResult.getResponse().getContentAsString())
                .path("data");
        assertThat(version.path("budgetTotal").asDouble()).isEqualTo(5000.0);
    }

    @Test
    void getCurrent_afterCreate_returnsActiveDQE() throws Exception {
        createDQE(projectId);

        mockMvc.perform(get("/api/v1/dqe/current")
                .param("projectId", projectId.toString())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isCurrent").value(true))
                .andExpect(jsonPath("$.data.projectId").value(projectId));
    }

    @Test
    void revisionDQE_incrementsVersionNumber() throws Exception {
        createDQE(projectId); // v1

        MvcResult r = mockMvc.perform(post("/api/v1/dqe")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new CreateDQERequest(projectId, "Révision suite à modifications"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.versionNumber").value(2))
                .andExpect(jsonPath("$.data.isCurrent").value(true))
                .andReturn();

        // L'historique doit contenir 2 versions
        mockMvc.perform(get("/api/v1/dqe/history")
                .param("projectId", projectId.toString())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    void deleteLigne_returns204() throws Exception {
        Long versionId = createDQE(projectId);
        Long ligneId   = addLigne(versionId, "REF-DEL", 5, 100);

        mockMvc.perform(delete("/api/v1/dqe/lignes/" + ligneId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());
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

    private Long createDQE(Long pId) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/v1/dqe")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateDQERequest(pId, "Notes initiales"))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString())
                .path("data").path("id").asLong();
    }

    private Long addLigne(Long versionId, String ref, double qte, double prix) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/v1/dqe/" + versionId + "/lignes")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AddLigneRequest(
                        ref, "Description " + ref, BigDecimal.valueOf(qte),
                        "M2", BigDecimal.valueOf(prix), 1))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString())
                .path("data").path("id").asLong();
    }
}
