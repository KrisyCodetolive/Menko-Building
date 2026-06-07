package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.exception.ProjectNotFoundException;
import com.menko.building.domain.model.Project;
import com.menko.building.domain.port.in.ProjectCommandUseCase;
import com.menko.building.domain.port.in.ProjectQueryUseCase;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.domain.valueobject.ProjectStatus;
import com.menko.building.presentation.advice.GlobalExceptionHandler;
import com.menko.building.presentation.rest.dto.response.ProjectResponse;
import com.menko.building.presentation.rest.mapper.ProjectDtoMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class ProjectControllerTest {

    @Mock ProjectQueryUseCase   projectQueryUseCase;
    @Mock ProjectCommandUseCase projectCommandUseCase;
    @Mock ProjectDtoMapper      projectDtoMapper;

    @InjectMocks ProjectController sut;

    private MockMvc mockMvc;

    private static final UsernamePasswordAuthenticationToken ADMIN_AUTH =
            UsernamePasswordAuthenticationToken.authenticated(
                    "42", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

    private static final UsernamePasswordAuthenticationToken CHEF_AUTH =
            UsernamePasswordAuthenticationToken.authenticated(
                    "7", null, List.of(new SimpleGrantedAuthority("ROLE_CHEF_CHANTIER")));

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(sut)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    // ===== GET /api/v1/projects =====

    @Test
    void listProjects_adminUser_returnsEmptyPagedResponse() throws Exception {
        when(projectQueryUseCase.listProjects(any(), any())).thenReturn(PageResult.empty(0, 20));

        mockMvc.perform(get("/api/v1/projects").principal(ADMIN_AUTH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(20))
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    void listProjects_chefChantier_filtersToAssignedProjects() throws Exception {
        when(projectQueryUseCase.listProjects(any(), any())).thenReturn(PageResult.empty(0, 20));

        mockMvc.perform(get("/api/v1/projects").principal(CHEF_AUTH))
                .andExpect(status().isOk());

        // Verify filter contains the chef's userId (7L) to restrict visible projects
        verify(projectQueryUseCase).listProjects(
                argThat(f -> Long.valueOf(7L).equals(f.assignedToUserId())),
                any());
    }

    @Test
    void listProjects_withPaginationParams_passes() throws Exception {
        when(projectQueryUseCase.listProjects(any(), any())).thenReturn(PageResult.empty(1, 10));

        mockMvc.perform(get("/api/v1/projects?page=1&size=10&search=chantier")
                        .principal(ADMIN_AUTH))
                .andExpect(status().isOk());
    }

    // ===== GET /api/v1/projects/{id} =====

    @Test
    void getProject_existingId_returns200() throws Exception {
        Project project = buildProject(1L, "PRJ-001", "Construction A");
        ProjectResponse dto = buildProjectResponse(1L, "PRJ-001", "Construction A");

        when(projectQueryUseCase.getProjectById(eq(1L), any(), anyBoolean())).thenReturn(project);
        when(projectDtoMapper.toResponse(project)).thenReturn(dto);

        mockMvc.perform(get("/api/v1/projects/1").principal(ADMIN_AUTH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.projectNumber").value("PRJ-001"))
                .andExpect(jsonPath("$.data.name").value("Construction A"));
    }

    @Test
    void getProject_notFound_returns404() throws Exception {
        when(projectQueryUseCase.getProjectById(eq(99L), any(), anyBoolean()))
                .thenThrow(new ProjectNotFoundException(99L));

        mockMvc.perform(get("/api/v1/projects/99").principal(ADMIN_AUTH))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("PROJECT_NOT_FOUND"));
    }

    // ===== POST /api/v1/projects =====

    @Test
    void createProject_validRequest_returns201() throws Exception {
        Project project = buildProject(2L, "PRJ-002", "Rénovation B");
        ProjectResponse dto = buildProjectResponse(2L, "PRJ-002", "Rénovation B");

        when(projectCommandUseCase.createProject(any())).thenReturn(project);
        when(projectDtoMapper.toResponse(project)).thenReturn(dto);

        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Rénovation B\",\"clientName\":\"Client SA\"}")
                        .principal(ADMIN_AUTH))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(2))
                .andExpect(jsonPath("$.data.name").value("Rénovation B"));
    }

    @Test
    void createProject_blankName_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"clientName\":\"Client SA\"}")
                        .principal(ADMIN_AUTH))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    // ===== DELETE /api/v1/projects/{id} =====

    @Test
    void deleteProject_existingId_returns204() throws Exception {
        doNothing().when(projectCommandUseCase).deleteProject(1L);

        mockMvc.perform(delete("/api/v1/projects/1").principal(ADMIN_AUTH))
                .andExpect(status().isNoContent());
    }

    // ===== Helpers =====

    private Project buildProject(Long id, String number, String name) {
        return Project.builder()
                .id(id).projectNumber(number).name(name)
                .clientName("Client Test").location("Dakar")
                .status(ProjectStatus.EN_COURS)
                .createdByUserId(42L).assignedUserIds(Set.of())
                .createdAt(Instant.now()).updatedAt(Instant.now())
                .build();
    }

    private ProjectResponse buildProjectResponse(Long id, String number, String name) {
        return new ProjectResponse(
                id, number, name, "Client Test", "Dakar", null,
                "EN_COURS", null, null, null, 42L, Set.of(), 0,
                Instant.now(), Instant.now());
    }
}
