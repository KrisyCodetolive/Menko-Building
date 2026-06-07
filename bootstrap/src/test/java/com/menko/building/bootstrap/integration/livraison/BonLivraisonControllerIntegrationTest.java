package com.menko.building.bootstrap.integration.livraison;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.menko.building.bootstrap.integration.AbstractIntegrationTest;
import com.menko.building.domain.valueobject.StatutLivraison;
import com.menko.building.domain.valueobject.Unite;
import com.menko.building.presentation.rest.dto.request.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BonLivraisonControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc      mockMvc;
    @Autowired ObjectMapper objectMapper;

    private String adminToken;
    private Long   projectId;
    private Long   fournisseurId;

    @BeforeEach
    void setUp() throws Exception {
        adminToken    = loginAsAdmin();
        projectId     = createProject("Projet Livraison " + UUID.randomUUID());
        fournisseurId = createFournisseur("Fournisseur BL " + UUID.randomUUID().toString().substring(0, 8));
    }

    @Test
    void listLivraisons_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/livraisons"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createBonLivraison_missingDeliveryWrite_returns403() throws Exception {
        mockMvc.perform(post("/api/v1/projects/" + projectId + "/livraisons")
                .with(user("99").authorities(
                        new SimpleGrantedAuthority("ROLE_CHEF_CHANTIER"),
                        new SimpleGrantedAuthority("MATERIAL_WRITE")))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateBonLivraisonRequest(
                        fournisseurId, LocalDate.now().plusDays(5), null))))
                .andExpect(status().isForbidden());
    }

    @Test
    void createBonLivraison_withAdmin_returns201WithPlanifieeStatus() throws Exception {
        mockMvc.perform(post("/api/v1/projects/" + projectId + "/livraisons")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateBonLivraisonRequest(
                        fournisseurId, LocalDate.now().plusDays(7), "Livraison urgente"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.statut").value("PLANIFIEE"))
                .andExpect(jsonPath("$.data.numero").isNotEmpty());
    }

    @Test
    void getBonLivraison_afterCreate_returns200() throws Exception {
        Long bonId = createBonLivraison(projectId, fournisseurId);

        mockMvc.perform(get("/api/v1/livraisons/" + bonId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(bonId))
                .andExpect(jsonPath("$.data.statut").value("PLANIFIEE"));
    }

    @Test
    void addLigne_toBonLivraison_returns201() throws Exception {
        Long bonId = createBonLivraison(projectId, fournisseurId);

        mockMvc.perform(post("/api/v1/livraisons/" + bonId + "/lignes")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateLigneBonLivraisonRequest(
                        null, "CIMENT-001", "Sacs de ciment 50kg",
                        BigDecimal.valueOf(100), Unite.U, null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.referenceMateriau").value("CIMENT-001"))
                .andExpect(jsonPath("$.data.quantite").value(100));
    }

    @Test
    void changeStatut_toLivree_returns200() throws Exception {
        Long bonId = createBonLivraison(projectId, fournisseurId);

        mockMvc.perform(patch("/api/v1/livraisons/" + bonId + "/statut")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new ChangeStatutLivraisonRequest(
                        StatutLivraison.LIVREE, LocalDate.now()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.statut").value("LIVREE"));
    }

    @Test
    void deleteBonLivraison_planifiee_returns204() throws Exception {
        Long bonId = createBonLivraison(projectId, fournisseurId);

        mockMvc.perform(delete("/api/v1/livraisons/" + bonId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/livraisons/" + bonId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void listByProject_returnsPaginatedResult() throws Exception {
        createBonLivraison(projectId, fournisseurId);
        createBonLivraison(projectId, fournisseurId);

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/livraisons")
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

    private Long createFournisseur(String nom) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/v1/fournisseurs")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateFournisseurRequest(
                        nom, null, null, null, null, null))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString())
                .path("data").path("id").asLong();
    }

    private Long createBonLivraison(Long pId, Long fId) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/v1/projects/" + pId + "/livraisons")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateBonLivraisonRequest(
                        fId, LocalDate.now().plusDays(3), null))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString())
                .path("data").path("id").asLong();
    }
}
