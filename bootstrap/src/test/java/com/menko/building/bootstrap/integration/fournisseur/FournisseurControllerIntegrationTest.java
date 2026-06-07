package com.menko.building.bootstrap.integration.fournisseur;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.menko.building.bootstrap.integration.AbstractIntegrationTest;
import com.menko.building.presentation.rest.dto.request.CreateFournisseurRequest;
import com.menko.building.presentation.rest.dto.request.LoginRequest;
import com.menko.building.presentation.rest.dto.request.UpdateFournisseurRequest;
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

class FournisseurControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc      mockMvc;
    @Autowired ObjectMapper objectMapper;

    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = loginAsAdmin();
    }

    @Test
    void listFournisseurs_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/fournisseurs"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "99", authorities = {"ROLE_CHEF_CHANTIER", "PLANNING_WRITE"})
    void createFournisseur_missingDeliveryWrite_returns403() throws Exception {
        mockMvc.perform(post("/api/v1/fournisseurs")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateFournisseurRequest(
                        "Fournisseur SA", null, null, null, null, null))))
                .andExpect(status().isForbidden());
    }

    @Test
    void createFournisseur_withAdmin_returns201() throws Exception {
        String nom = "BTP Matériaux " + UUID.randomUUID().toString().substring(0, 8);

        mockMvc.perform(post("/api/v1/fournisseurs")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateFournisseurRequest(
                        nom, "12345678901234", "contact@btp.sn",
                        "+221331234567", "12 Rue Industrie, Dakar", null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.nom").value(nom))
                .andExpect(jsonPath("$.data.active").value(true));
    }

    @Test
    void getFournisseur_afterCreate_returns200() throws Exception {
        Long fId = createFournisseur("Fournisseur Get " + UUID.randomUUID().toString().substring(0, 6));

        mockMvc.perform(get("/api/v1/fournisseurs/" + fId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(fId));
    }

    @Test
    void listFournisseurs_returnsPaginatedResult() throws Exception {
        createFournisseur("Fouirn Liste A " + UUID.randomUUID().toString().substring(0, 4));

        mockMvc.perform(get("/api/v1/fournisseurs")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    void updateFournisseur_returns200WithUpdatedData() throws Exception {
        Long fId = createFournisseur("Fournisseur Update " + UUID.randomUUID().toString().substring(0, 6));

        mockMvc.perform(put("/api/v1/fournisseurs/" + fId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new UpdateFournisseurRequest(
                        "Nouveau Nom SARL", null, "nouveau@email.sn",
                        null, null, "Note mise à jour", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nom").value("Nouveau Nom SARL"))
                .andExpect(jsonPath("$.data.email").value("nouveau@email.sn"));
    }

    @Test
    void deleteFournisseur_returns204() throws Exception {
        Long fId = createFournisseur("Fournisseur Delete " + UUID.randomUUID().toString().substring(0, 6));

        mockMvc.perform(delete("/api/v1/fournisseurs/" + fId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/fournisseurs/" + fId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void getFournisseur_notFound_returns404() throws Exception {
        mockMvc.perform(get("/api/v1/fournisseurs/999999")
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
}
