package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.model.Project;
import com.menko.building.domain.port.in.ProjectCommandUseCase;
import com.menko.building.domain.port.in.ProjectQueryUseCase;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.presentation.rest.dto.request.AssignUserRequest;
import com.menko.building.presentation.rest.dto.request.CreateProjectRequest;
import com.menko.building.presentation.rest.dto.request.UpdateProjectRequest;
import com.menko.building.presentation.rest.dto.response.*;
import com.menko.building.presentation.rest.mapper.ProjectDtoMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/projects")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer")
@Tag(name = "Projets", description = "Gestion des projets de construction")
public class ProjectController {

    private static final Set<String> RESTRICTED_ROLES =
            Set.of("ROLE_CHEF_CHANTIER", "ROLE_RESPONSABLE_LOGISTIQUE");

    private final ProjectQueryUseCase   projectQueryUseCase;
    private final ProjectCommandUseCase projectCommandUseCase;
    private final ProjectDtoMapper      projectDtoMapper;

    @GetMapping
    @PreAuthorize("hasAuthority('PROJECT_READ')")
    @Operation(summary = "Liste des projets",
               description = "Paginée. Les CHEF_CHANTIER et RESPONSABLE_LOGISTIQUE ne voient que leurs projets affectés.")
    public ResponseEntity<ApiResponse<PaginatedResponse<ProjectSummaryResponse>>> listProjects(
            @RequestParam(required = false) String  search,
            @RequestParam(required = false) String  status,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication) {

        Long requestingUserId = Long.parseLong(authentication.getName());
        Long filterUserId     = isRestricted(authentication) ? requestingUserId : null;

        PageResult<Project> result = projectQueryUseCase.listProjects(
                new ProjectQueryUseCase.ProjectFilter(search, status, filterUserId),
                new PageRequest(page, Math.min(size, PageRequest.MAX_SIZE), "createdAt", "DESC")
        );
        List<ProjectSummaryResponse> content = result.content().stream()
                .map(projectDtoMapper::toSummaryResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(new PaginatedResponse<>(
                content, result.page(), result.size(),
                result.totalElements(), result.totalPages(),
                result.first(), result.last()
        )));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PROJECT_READ')")
    @Operation(summary = "Détail d'un projet")
    public ResponseEntity<ApiResponse<ProjectResponse>> getProject(
            @PathVariable Long id,
            Authentication authentication) {

        Long requestingUserId = Long.parseLong(authentication.getName());
        boolean restricted    = isRestricted(authentication);

        Project project = projectQueryUseCase.getProjectById(id, requestingUserId, restricted);
        return ResponseEntity.ok(ApiResponse.success(projectDtoMapper.toResponse(project)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PROJECT_WRITE')")
    @Operation(summary = "Créer un projet")
    public ResponseEntity<ApiResponse<ProjectResponse>> createProject(
            @RequestBody @Valid CreateProjectRequest request,
            Authentication authentication) {

        Long createdByUserId = Long.parseLong(authentication.getName());
        Project project = projectCommandUseCase.createProject(new ProjectCommandUseCase.CreateCommand(
                request.name(),
                request.clientName(),
                request.location(),
                request.description(),
                request.startDate(),
                request.plannedEndDate(),
                createdByUserId
        ));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Projet créé avec succès", projectDtoMapper.toResponse(project)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PROJECT_WRITE')")
    @Operation(summary = "Modifier un projet")
    public ResponseEntity<ApiResponse<ProjectResponse>> updateProject(
            @PathVariable Long id,
            @RequestBody @Valid UpdateProjectRequest request) {

        Project project = projectCommandUseCase.updateProject(new ProjectCommandUseCase.UpdateCommand(
                id,
                request.name(),
                request.clientName(),
                request.location(),
                request.description(),
                request.status(),
                request.startDate(),
                request.plannedEndDate(),
                request.actualEndDate()
        ));
        return ResponseEntity.ok(ApiResponse.success("Projet mis à jour", projectDtoMapper.toResponse(project)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('PROJECT_DELETE')")
    @Operation(summary = "Supprimer un projet", description = "Suppression définitive avec cascade (affectations, intervenants)")
    public ResponseEntity<Void> deleteProject(@PathVariable Long id) {
        projectCommandUseCase.deleteProject(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAuthority('PROJECT_WRITE')")
    @Operation(summary = "Affecter un utilisateur au projet")
    public ResponseEntity<ApiResponse<Void>> assignUser(
            @PathVariable Long id,
            @RequestBody @Valid AssignUserRequest request) {

        projectCommandUseCase.assignUser(id, request.userId());
        return ResponseEntity.ok(ApiResponse.success("Utilisateur affecté au projet"));
    }

    @DeleteMapping("/{id}/assign/{userId}")
    @PreAuthorize("hasAuthority('PROJECT_WRITE')")
    @Operation(summary = "Désaffecter un utilisateur du projet")
    public ResponseEntity<Void> unassignUser(
            @PathVariable Long id,
            @PathVariable Long userId) {

        projectCommandUseCase.unassignUser(id, userId);
        return ResponseEntity.noContent().build();
    }

    private boolean isRestricted(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> RESTRICTED_ROLES.contains(a.getAuthority()));
    }
}
