package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.model.Materiau;
import com.menko.building.domain.model.MateriauUtilisation;
import com.menko.building.domain.port.in.MateriauCommandUseCase;
import com.menko.building.domain.port.in.MateriauQueryUseCase;
import com.menko.building.presentation.rest.dto.request.AddUtilisationRequest;
import com.menko.building.presentation.rest.dto.request.CreateMateriauRequest;
import com.menko.building.presentation.rest.dto.request.UpdateMateriauRequest;
import com.menko.building.presentation.rest.dto.response.ApiResponse;
import com.menko.building.presentation.rest.dto.response.MateriauResponse;
import com.menko.building.presentation.rest.dto.response.MateriauUtilisationResponse;
import com.menko.building.presentation.rest.mapper.MateriauDtoMapper;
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

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer")
@Tag(name = "Matériaux", description = "Suivi des matériaux par projet — déclaration, utilisations, seuil d'alerte")
public class MateriauController {

    private final MateriauCommandUseCase materiauCommandUseCase;
    private final MateriauQueryUseCase   materiauQueryUseCase;
    private final MateriauDtoMapper      materiauDtoMapper;

    @GetMapping("/projects/{projectId}/materiaux")
    @PreAuthorize("hasAuthority('MATERIAL_READ')")
    @Operation(summary = "Liste des matériaux d'un projet",
               description = "Inclut quantiteRestante et alerteSeuilBas pour chaque matériau.")
    public ResponseEntity<ApiResponse<List<MateriauResponse>>> getMateriaux(
            @PathVariable Long projectId) {
        List<MateriauResponse> result = materiauQueryUseCase.getProjectMateriaux(projectId)
                .stream().map(materiauDtoMapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/materiaux/{id}")
    @PreAuthorize("hasAuthority('MATERIAL_READ')")
    @Operation(summary = "Détail d'un matériau")
    public ResponseEntity<ApiResponse<MateriauResponse>> getMateriau(@PathVariable Long id) {
        Materiau materiau = materiauQueryUseCase.getMateriauById(id);
        return ResponseEntity.ok(ApiResponse.success(materiauDtoMapper.toResponse(materiau)));
    }

    @PostMapping("/projects/{projectId}/materiaux")
    @PreAuthorize("hasAuthority('MATERIAL_WRITE')")
    @Operation(summary = "Déclarer un matériau pour un projet",
               description = "quantiteRestante est initialisée à quantiteDeclaree.")
    public ResponseEntity<ApiResponse<MateriauResponse>> createMateriau(
            @PathVariable Long projectId,
            @RequestBody @Valid CreateMateriauRequest request) {
        Materiau materiau = materiauCommandUseCase.createMateriau(new MateriauCommandUseCase.CreateMateriauCommand(
                projectId,
                request.reference(),
                request.description(),
                request.quantiteDeclaree(),
                request.unite(),
                request.seuilAlerte()
        ));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Matériau déclaré", materiauDtoMapper.toResponse(materiau)));
    }

    @PutMapping("/materiaux/{id}")
    @PreAuthorize("hasAuthority('MATERIAL_WRITE')")
    @Operation(summary = "Mettre à jour un matériau",
               description = "Si quantiteDeclaree change, quantiteRestante est recalculée automatiquement.")
    public ResponseEntity<ApiResponse<MateriauResponse>> updateMateriau(
            @PathVariable Long id,
            @RequestBody @Valid UpdateMateriauRequest request) {
        Materiau materiau = materiauCommandUseCase.updateMateriau(new MateriauCommandUseCase.UpdateMateriauCommand(
                id,
                request.reference(),
                request.description(),
                request.quantiteDeclaree(),
                request.unite(),
                request.seuilAlerte()
        ));
        return ResponseEntity.ok(ApiResponse.success("Matériau mis à jour", materiauDtoMapper.toResponse(materiau)));
    }

    @DeleteMapping("/materiaux/{id}")
    @PreAuthorize("hasAuthority('MATERIAL_WRITE')")
    @Operation(summary = "Supprimer un matériau")
    public ResponseEntity<Void> deleteMateriau(@PathVariable Long id) {
        materiauCommandUseCase.deleteMateriau(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/materiaux/{id}/utilisations")
    @PreAuthorize("hasAuthority('MATERIAL_WRITE')")
    @Operation(summary = "Enregistrer une utilisation de matériau",
               description = "Décrémente automatiquement quantiteRestante.")
    public ResponseEntity<ApiResponse<MateriauUtilisationResponse>> addUtilisation(
            @PathVariable Long id,
            @RequestBody @Valid AddUtilisationRequest request,
            Authentication auth) {
        Long userId = Long.parseLong(auth.getName());
        MateriauUtilisation utilisation = materiauCommandUseCase.addUtilisation(
                new MateriauCommandUseCase.AddUtilisationCommand(
                        id,
                        request.quantite(),
                        request.dateUtilisation(),
                        request.notes(),
                        userId
                ));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Utilisation enregistrée", materiauDtoMapper.toResponse(utilisation)));
    }

    @GetMapping("/materiaux/{id}/utilisations")
    @PreAuthorize("hasAuthority('MATERIAL_READ')")
    @Operation(summary = "Historique des utilisations d'un matériau")
    public ResponseEntity<ApiResponse<List<MateriauUtilisationResponse>>> getUtilisations(
            @PathVariable Long id) {
        List<MateriauUtilisationResponse> result = materiauQueryUseCase.getUtilisations(id)
                .stream().map(materiauDtoMapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
