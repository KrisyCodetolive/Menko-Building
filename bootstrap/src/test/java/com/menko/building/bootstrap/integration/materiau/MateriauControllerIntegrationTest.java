package com.menko.building.bootstrap.integration.materiau;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.menko.building.bootstrap.integration.AbstractIntegrationTest;
import com.menko.building.domain.valueobject.Unite;
import com.menko.building.presentation.rest.dto.request.AddUtilisationRequest;
import com.menko.building.presentation.rest.dto.request.CreateMateriauRequest;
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
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MateriauControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc      mockMvc;
    @Autowired ObjectMapper objectMapper;

    private String adminToken;
    private Long   projectId;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = loginAsAdmin();
        projectId  = createProject("Projet Matériaux " + UUID.randomUUID());
    }

    @Test
    void getMateriaux_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/materiaux"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createMateriau_missingMaterialWrite_returns403() throws Exception {
        mockMvc.perform(post("/api/v1/projects/" + projectId + "/materiaux")
                .with(user("99").authorities(
                        new SimpleGrantedAuthority("ROLE_RESPONSABLE_LOGISTIQUE"),
                        new SimpleGrantedAuthority("DELIVERY_READ")))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateMateriauRequest(
                        "REF-001", "Ciment Portland", BigDecimal.valueOf(100),
                        Unite.KG, BigDecimal.valueOf(20)))))
                .andExpect(status().isForbidden());
    }

    @Test
    void createMateriau_withAdmin_returns201() throws Exception {
        mockMvc.perform(post("/api/v1/projects/" + projectId + "/materiaux")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateMateriauRequest(
                        "CIM-001", "Ciment CEM II 42.5",
                        BigDecimal.valueOf(500), Unite.KG, BigDecimal.valueOf(50)))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.reference").value("CIM-001"))
                .andExpect(jsonPath("$.data.quantiteDeclaree").value(500))
                .andExpect(jsonPath("$.data.quantiteRestante").value(500));
    }

    @Test
    void addUtilisation_decrementsQuantiteRestante() throws Exception {
        Long matId = createMateriau("ACIER-001", "Fer à béton", 200, Unite.KG);

        // Utiliser 50 KG
        mockMvc.perform(post("/api/v1/materiaux/" + matId + "/utilisations")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AddUtilisationRequest(
                        BigDecimal.valueOf(50), LocalDate.now(), "Semelle filante"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.quantite").value(50));

        // Vérifier que quantiteRestante = 200 - 50 = 150
        MvcResult r = mockMvc.perform(get("/api/v1/materiaux/" + matId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode data = objectMapper.readTree(r.getResponse().getContentAsString()).path("data");
        assertThat(data.path("quantiteRestante").asDouble()).isEqualTo(150.0);
    }

    @Test
    void getUtilisations_afterAddUtilisation_returnsHistory() throws Exception {
        Long matId = createMateriau("SABLE-001", "Sable de rivière", 1000, Unite.M3);
        addUtilisation(matId, 100);
        addUtilisation(matId, 50);

        mockMvc.perform(get("/api/v1/materiaux/" + matId + "/utilisations")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    void deleteMateriau_returns204() throws Exception {
        Long matId = createMateriau("DEL-001", "Matériau à supprimer", 10, Unite.U);

        mockMvc.perform(delete("/api/v1/materiaux/" + matId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/materiaux/" + matId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void getMateriau_notFound_returns404() throws Exception {
        mockMvc.perform(get("/api/v1/materiaux/999999")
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

    private Long createMateriau(String ref, String desc, double qte, Unite unite) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/v1/projects/" + projectId + "/materiaux")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateMateriauRequest(
                        ref, desc, BigDecimal.valueOf(qte), unite, BigDecimal.valueOf(10)))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString())
                .path("data").path("id").asLong();
    }

    private void addUtilisation(Long matId, double qte) throws Exception {
        mockMvc.perform(post("/api/v1/materiaux/" + matId + "/utilisations")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AddUtilisationRequest(
                        BigDecimal.valueOf(qte), LocalDate.now(), null))))
                .andExpect(status().isCreated());
    }
}
