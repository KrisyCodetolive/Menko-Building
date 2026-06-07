package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.model.Intervenant;
import com.menko.building.domain.port.in.IntervenantCommandUseCase;
import com.menko.building.domain.port.in.IntervenantQueryUseCase;
import com.menko.building.presentation.rest.dto.request.CreateIntervenantRequest;
import com.menko.building.presentation.rest.dto.response.ApiResponse;
import com.menko.building.presentation.rest.dto.response.IntervenantResponse;
import com.menko.building.presentation.rest.mapper.IntervenantDtoMapper;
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
@RequestMapping("/api/v1/projects/{projectId}/intervenants")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer")
@Tag(name = "Intervenants", description = "Contacts et intervenants par projet")
public class IntervenantController {

    private final IntervenantQueryUseCase   intervenantQueryUseCase;
    private final IntervenantCommandUseCase intervenantCommandUseCase;
    private final IntervenantDtoMapper      intervenantDtoMapper;

    @GetMapping
    @PreAuthorize("hasAuthority('INTERVENANT_READ')")
    @Operation(summary = "Liste des intervenants du projet")
    public ResponseEntity<ApiResponse<List<IntervenantResponse>>> listIntervenants(
            @PathVariable Long projectId) {

        List<IntervenantResponse> list = intervenantQueryUseCase.listByProject(projectId)
                .stream().map(intervenantDtoMapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.success(list));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('INTERVENANT_READ')")
    @Operation(summary = "Détail d'un intervenant")
    public ResponseEntity<ApiResponse<IntervenantResponse>> getIntervenant(
            @PathVariable Long projectId,
            @PathVariable Long id) {

        Intervenant intervenant = intervenantQueryUseCase.getById(id);
        return ResponseEntity.ok(ApiResponse.success(intervenantDtoMapper.toResponse(intervenant)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('INTERVENANT_WRITE')")
    @Operation(summary = "Ajouter un intervenant au projet")
    public ResponseEntity<ApiResponse<IntervenantResponse>> createIntervenant(
            @PathVariable Long projectId,
            @RequestBody @Valid CreateIntervenantRequest request) {

        Intervenant intervenant = intervenantCommandUseCase.createIntervenant(
                new IntervenantCommandUseCase.CreateCommand(
                        projectId,
                        request.firstName(),
                        request.lastName(),
                        request.role(),
                        request.company(),
                        request.email(),
                        request.phone()
                )
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Intervenant ajouté", intervenantDtoMapper.toResponse(intervenant)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('INTERVENANT_WRITE')")
    @Operation(summary = "Supprimer un intervenant du projet")
    public ResponseEntity<Void> deleteIntervenant(
            @PathVariable Long projectId,
            @PathVariable Long id) {

        intervenantCommandUseCase.deleteIntervenant(id);
        return ResponseEntity.noContent().build();
    }
}
