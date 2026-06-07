package com.menko.building.bootstrap.integration.planning;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.menko.building.bootstrap.integration.AbstractIntegrationTest;
import com.menko.building.domain.valueobject.PhaseType;
import com.menko.building.presentation.rest.dto.request.CreatePhaseRequest;
import com.menko.building.presentation.rest.dto.request.CreateProjectRequest;
import com.menko.building.presentation.rest.dto.request.LoginRequest;
import com.menko.building.presentation.rest.dto.request.UpdateAvancementRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PlanningControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired MockMvc      mockMvc;
    @Autowired ObjectMapper objectMapper;

    private String adminToken;
    private Long   projectId;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = loginAsAdmin();
        projectId  = createProject("Projet Planning " + UUID.randomUUID());
    }

    @Test
    void getPlanning_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/projects/" + projectId + "/planning"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createPhase_missingPlanningWrite_returns403() throws Exception {
        mockMvc.perform(post("/api/v1/projects/" + projectId + "/planning")
                .with(user("99").authorities(
                        new SimpleGrantedAuthority("ROLE_RESPONSABLE_LOGISTIQUE"),
                        new SimpleGrantedAuthority("DELIVERY_READ")))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreatePhaseRequest(
                        "Gros Œuvre", PhaseType.GROS_OEUVRE,
                        LocalDate.now(), LocalDate.now().plusMonths(3),
                        null, null, 1))))
                .andExpect(status().isForbidden());
    }

    @Test
    void createPhase_withAdmin_returns201() throws Exception {
        mockMvc.perform(post("/api/v1/projects/" + projectId + "/planning")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreatePhaseRequest(
                        "Gros Œuvre", PhaseType.GROS_OEUVRE,
                        LocalDate.now(), LocalDate.now().plusMonths(3),
                        null, "Fondations et structure", 1))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.nom").value("Gros Œuvre"))
                .andExpect(jsonPath("$.data.avancement").value(0))
                .andExpect(jsonPath("$.data.type").value("GROS_OEUVRE"));
    }

    @Test
    void getPlanning_afterCreatePhases_returnsAllPhases() throws Exception {
        createPhase(projectId, "Phase 1", PhaseType.GROS_OEUVRE, 1);
        createPhase(projectId, "Phase 2", PhaseType.SECOND_OEUVRE, 2);

        mockMvc.perform(get("/api/v1/projects/" + projectId + "/planning")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    void updateAvancement_setsPercentage() throws Exception {
        Long phaseId = createPhase(projectId, "Fondations", PhaseType.GROS_OEUVRE, 1);

        mockMvc.perform(patch("/api/v1/planning/" + phaseId + "/avancement")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new UpdateAvancementRequest(75))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.avancement").value(75));
    }

    @Test
    void updateAvancement_above100_returns400() throws Exception {
        Long phaseId = createPhase(projectId, "Finitions", PhaseType.FINITIONS, 1);

        mockMvc.perform(patch("/api/v1/planning/" + phaseId + "/avancement")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new UpdateAvancementRequest(150))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deletePhase_returns204() throws Exception {
        Long phaseId = createPhase(projectId, "Phase à supprimer", PhaseType.CUSTOM, 1);

        mockMvc.perform(delete("/api/v1/planning/" + phaseId)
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

    private Long createPhase(Long pId, String nom, PhaseType type, int ordre) throws Exception {
        MvcResult r = mockMvc.perform(post("/api/v1/projects/" + pId + "/planning")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreatePhaseRequest(
                        nom, type, LocalDate.now(), LocalDate.now().plusMonths(2),
                        null, null, ordre))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString())
                .path("data").path("id").asLong();
    }
}
