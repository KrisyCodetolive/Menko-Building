package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.model.Fournisseur;
import com.menko.building.domain.port.in.FournisseurCommandUseCase;
import com.menko.building.domain.port.in.FournisseurQueryUseCase;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.presentation.rest.dto.request.CreateFournisseurRequest;
import com.menko.building.presentation.rest.dto.request.UpdateFournisseurRequest;
import com.menko.building.presentation.rest.dto.response.ApiResponse;
import com.menko.building.presentation.rest.dto.response.FournisseurResponse;
import com.menko.building.presentation.rest.dto.response.PaginatedResponse;
import com.menko.building.presentation.rest.mapper.FournisseurDtoMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/fournisseurs")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer")
@Tag(name = "Fournisseurs", description = "Gestion du répertoire des fournisseurs")
public class FournisseurController {

    private final FournisseurCommandUseCase fournisseurCommandUseCase;
    private final FournisseurQueryUseCase   fournisseurQueryUseCase;
    private final FournisseurDtoMapper      fournisseurDtoMapper;

    @GetMapping
    @PreAuthorize("hasAuthority('DELIVERY_READ')")
    @Operation(summary = "Liste des fournisseurs",
               description = "Filtrable par nom/SIRET (?search=) et état actif (?activeOnly=true).")
    public ResponseEntity<ApiResponse<PaginatedResponse<FournisseurResponse>>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean activeOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResult<Fournisseur> result = fournisseurQueryUseCase.listFournisseurs(
                search, activeOnly, PageRequest.of(page, size));
        PaginatedResponse<FournisseurResponse> response = new PaginatedResponse<>(
                result.content().stream().map(fournisseurDtoMapper::toResponse).toList(),
                result.page(), result.size(), result.totalElements(),
                result.totalPages(), result.first(), result.last());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('DELIVERY_READ')")
    @Operation(summary = "Détail d'un fournisseur")
    public ResponseEntity<ApiResponse<FournisseurResponse>> get(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(
                fournisseurDtoMapper.toResponse(fournisseurQueryUseCase.getFournisseur(id))));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('DELIVERY_WRITE')")
    @Operation(summary = "Créer un fournisseur")
    public ResponseEntity<ApiResponse<FournisseurResponse>> create(
            @RequestBody @Valid CreateFournisseurRequest request) {
        Fournisseur fournisseur = fournisseurCommandUseCase.createFournisseur(
                new FournisseurCommandUseCase.CreateFournisseurCommand(
                        request.nom(), request.siret(), request.email(),
                        request.telephone(), request.adresse(), request.notes()));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Fournisseur créé", fournisseurDtoMapper.toResponse(fournisseur)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('DELIVERY_WRITE')")
    @Operation(summary = "Mettre à jour un fournisseur")
    public ResponseEntity<ApiResponse<FournisseurResponse>> update(
            @PathVariable Long id,
            @RequestBody @Valid UpdateFournisseurRequest request) {
        Fournisseur fournisseur = fournisseurCommandUseCase.updateFournisseur(
                new FournisseurCommandUseCase.UpdateFournisseurCommand(
                        id, request.nom(), request.siret(), request.email(),
                        request.telephone(), request.adresse(), request.notes(), request.active()));
        return ResponseEntity.ok(ApiResponse.success("Fournisseur mis à jour", fournisseurDtoMapper.toResponse(fournisseur)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('DELIVERY_WRITE')")
    @Operation(summary = "Supprimer un fournisseur")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        fournisseurCommandUseCase.deleteFournisseur(id);
        return ResponseEntity.noContent().build();
    }
}
