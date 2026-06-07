package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.model.PlanningPhase;
import com.menko.building.domain.port.in.PlanningCommandUseCase;
import com.menko.building.domain.port.in.PlanningQueryUseCase;
import com.menko.building.presentation.rest.dto.request.CreatePhaseRequest;
import com.menko.building.presentation.rest.dto.request.UpdateAvancementRequest;
import com.menko.building.presentation.rest.dto.request.UpdatePhaseRequest;
import com.menko.building.presentation.rest.dto.response.ApiResponse;
import com.menko.building.presentation.rest.dto.response.PlanningPhaseResponse;
import com.menko.building.presentation.rest.mapper.PlanningDtoMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer")
@Tag(name = "Planning", description = "Planning d'exécution par projet — phases, avancement, vue Gantt")
public class PlanningController {

    private final PlanningCommandUseCase planningCommandUseCase;
    private final PlanningQueryUseCase   planningQueryUseCase;
    private final PlanningDtoMapper      planningDtoMapper;

    @GetMapping("/projects/{projectId}/planning")
    @PreAuthorize("hasAuthority('PLANNING_READ')")
    @Operation(summary = "Planning d'un projet", description = "Retourne toutes les phases triées par ordre (vue Gantt-ready).")
    public ResponseEntity<ApiResponse<List<PlanningPhaseResponse>>> getPlanning(
            @PathVariable Long projectId) {
        List<PlanningPhaseResponse> phases = planningQueryUseCase.getProjectPlanning(projectId)
                .stream().map(planningDtoMapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.success(phases));
    }

    @PostMapping("/projects/{projectId}/planning")
    @PreAuthorize("hasAuthority('PLANNING_WRITE')")
    @Operation(summary = "Créer une phase de planning")
    public ResponseEntity<ApiResponse<PlanningPhaseResponse>> createPhase(
            @PathVariable Long projectId,
            @RequestBody @Valid CreatePhaseRequest request) {
        PlanningPhase phase = planningCommandUseCase.createPhase(new PlanningCommandUseCase.CreatePhaseCommand(
                projectId,
                request.nom(),
                request.type(),
                request.dateDebut(),
                request.dateFinPrevue(),
                request.responsableId(),
                request.description(),
                request.ordre()
        ));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Phase créée", planningDtoMapper.toResponse(phase)));
    }

    @PutMapping("/planning/{id}")
    @PreAuthorize("hasAuthority('PLANNING_WRITE')")
    @Operation(summary = "Mettre à jour une phase")
    public ResponseEntity<ApiResponse<PlanningPhaseResponse>> updatePhase(
            @PathVariable Long id,
            @RequestBody @Valid UpdatePhaseRequest request) {
        PlanningPhase phase = planningCommandUseCase.updatePhase(new PlanningCommandUseCase.UpdatePhaseCommand(
                id,
                request.nom(),
                request.type(),
                request.dateDebut(),
                request.dateFinPrevue(),
                request.dateFinReelle(),
                request.responsableId(),
                request.description(),
                request.ordre()
        ));
        return ResponseEntity.ok(ApiResponse.success("Phase mise à jour", planningDtoMapper.toResponse(phase)));
    }

    @PatchMapping("/planning/{id}/avancement")
    @PreAuthorize("hasAuthority('PLANNING_WRITE')")
    @Operation(summary = "Mettre à jour l'avancement d'une phase (0–100)")
    public ResponseEntity<ApiResponse<PlanningPhaseResponse>> updateAvancement(
            @PathVariable Long id,
            @RequestBody @Valid UpdateAvancementRequest request) {
        PlanningPhase phase = planningCommandUseCase.updateAvancement(
                new PlanningCommandUseCase.UpdateAvancementCommand(id, request.avancement()));
        return ResponseEntity.ok(ApiResponse.success("Avancement mis à jour", planningDtoMapper.toResponse(phase)));
    }

    @DeleteMapping("/planning/{id}")
    @PreAuthorize("hasAuthority('PLANNING_WRITE')")
    @Operation(summary = "Supprimer une phase")
    public ResponseEntity<Void> deletePhase(@PathVariable Long id) {
        planningCommandUseCase.deletePhase(id);
        return ResponseEntity.noContent().build();
    }
}
