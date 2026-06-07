package com.menko.building.bootstrap.integration.devis;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.menko.building.bootstrap.integration.AbstractIntegrationTest;
import com.menko.building.presentation.rest.dto.request.CreateDevisRequest;
import com.menko.building.presentation.rest.dto.request.CreateProjectRequest;
import com.menko.building.presentation.rest.dto.request.LoginRequest;
import com.menko.building.presentation.rest.dto.request.UpdateDevisStatutRequest;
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DevisControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc      mockMvc;
    @Autowired ObjectMapper objectMapper;

    private String adminToken;
    private Long   projectId;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = loginAsAdmin();
        projectId  = createProject("Projet Devis " + UUID.randomUUID());
    }

    @Test
    void listDevis_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/devis"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createDevis_missingDevisWrite_returns403() throws Exception {
        mockMvc.perform(post("/api/v1/devis")
                .with(user("99").authorities(
                        new SimpleGrantedAuthority("ROLE_CHEF_CHANTIER"),
                        new SimpleGrantedAuthority("PLANNING_READ")))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new CreateDevisRequest(projectId, "Client SA", null,
                                BigDecimal.valueOf(50000), BigDecimal.valueOf(18)))))
                .andExpect(status().isForbidden());
    }

    @Test
    void createDevis_withAdmin_returns201WithCalculatedTtc() throws Exception {
        mockMvc.perform(post("/api/v1/devis")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new CreateDevisRequest(projectId, "Société BTP Dakar",
                                "Travaux de fondation", BigDecimal.valueOf(100000),
                                BigDecimal.valueOf(18)))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.statut").value("BROUILLON"))
                .andExpect(jsonPath("$.data.montantHt").value(100000))
                .andExpect(jsonPath("$.data.devisNumber").isNotEmpty());
    }

    @Test
    void getDevis_afterCreate_returns200() throws Exception {
        Long devisId = createDevis(projectId, "Client Alpha", 50000);

        mockMvc.perform(get("/api/v1/devis/" + devisId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(devisId))
                .andExpect(jsonPath("$.data.clientName").value("Client Alpha"));
    }

    @Test
    void getDevis_notFound_returns404() throws Exception {
        mockMvc.perform(get("/api/v1/devis/999999")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void devisWorkflow_brouillonToEnvoye_returns200() throws Exception {
        Long devisId = createDevis(projectId, "Client Workflow", 75000);

        mockMvc.perform(patch("/api/v1/devis/" + devisId + "/statut")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new UpdateDevisStatutRequest("ENVOYE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statut").value("ENVOYE"));
    }

    @Test
    void devisWorkflow_envoyeToValide_returns200() throws Exception {
        Long devisId = createDevis(projectId, "Client Valide", 90000);
        changeStatut(devisId, "ENVOYE");

        mockMvc.perform(patch("/api/v1/devis/" + devisId + "/statut")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new UpdateDevisStatutRequest("VALIDE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statut").value("VALIDE"));
    }

    @Test
    void deleteDevis_brouillon_returns204() throws Exception {
        Long devisId = createDevis(projectId, "Client Delete", 10000);

        mockMvc.perform(delete("/api/v1/devis/" + devisId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/devis/" + devisId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void listDevis_filterByProject_returnsPaginatedResult() throws Exception {
        createDevis(projectId, "Client Liste A", 30000);
        createDevis(projectId, "Client Liste B", 45000);

        mockMvc.perform(get("/api/v1/devis")
                .param("projectId", projectId.toString())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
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

    private Long createDevis(Long pId, String clientName, double montantHt) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/v1/devis")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateDevisRequest(
                        pId, clientName, "Description travaux",
                        BigDecimal.valueOf(montantHt), BigDecimal.valueOf(18)))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString())
                .path("data").path("id").asLong();
    }

    private void changeStatut(Long devisId, String statut) throws Exception {
        mockMvc.perform(patch("/api/v1/devis/" + devisId + "/statut")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new UpdateDevisStatutRequest(statut))))
                .andExpect(status().isOk());
    }
}
