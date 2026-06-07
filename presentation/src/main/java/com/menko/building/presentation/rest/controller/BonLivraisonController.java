package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.model.BonLivraison;
import com.menko.building.domain.model.LigneBonLivraison;
import com.menko.building.domain.port.in.BonLivraisonCommandUseCase;
import com.menko.building.domain.port.in.BonLivraisonQueryUseCase;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.domain.valueobject.StatutLivraison;
import com.menko.building.presentation.rest.dto.request.ChangeStatutLivraisonRequest;
import com.menko.building.presentation.rest.dto.request.CreateBonLivraisonRequest;
import com.menko.building.presentation.rest.dto.request.CreateLigneBonLivraisonRequest;
import com.menko.building.presentation.rest.dto.request.UpdateBonLivraisonRequest;
import com.menko.building.presentation.rest.dto.response.ApiResponse;
import com.menko.building.presentation.rest.dto.response.BonLivraisonResponse;
import com.menko.building.presentation.rest.dto.response.LigneBonLivraisonResponse;
import com.menko.building.presentation.rest.dto.response.PaginatedResponse;
import com.menko.building.presentation.rest.mapper.BonLivraisonDtoMapper;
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
@Tag(name = "Bons de livraison", description = "Gestion logistique — bons de livraison fournisseurs et mise à jour automatique du stock")
public class BonLivraisonController {

    private final BonLivraisonCommandUseCase commandUseCase;
    private final BonLivraisonQueryUseCase   queryUseCase;
    private final BonLivraisonDtoMapper      mapper;

    @GetMapping("/projects/{projectId}/livraisons")
    @PreAuthorize("hasAuthority('DELIVERY_READ')")
    @Operation(summary = "Liste des bons de livraison d'un projet",
               description = "Filtrable par statut (?statut=PLANIFIEE|LIVREE|PARTIELLE|ANNULEE). Paginé.")
    public ResponseEntity<ApiResponse<PaginatedResponse<BonLivraisonResponse>>> listByProject(
            @PathVariable Long projectId,
            @RequestParam(required = false) StatutLivraison statut,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageResult<BonLivraison> result = queryUseCase.listByProject(projectId, statut, PageRequest.of(page, size));
        PaginatedResponse<BonLivraisonResponse> response = new PaginatedResponse<>(
                result.content().stream().map(mapper::toResponse).toList(),
                result.page(), result.size(), result.totalElements(),
                result.totalPages(), result.first(), result.last());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/livraisons/{id}")
    @PreAuthorize("hasAuthority('DELIVERY_READ')")
    @Operation(summary = "Détail d'un bon de livraison")
    public ResponseEntity<ApiResponse<BonLivraisonResponse>> get(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(queryUseCase.getBonLivraison(id))));
    }

    @PostMapping("/projects/{projectId}/livraisons")
    @PreAuthorize("hasAuthority('DELIVERY_WRITE')")
    @Operation(summary = "Créer un bon de livraison",
               description = "Le numéro BL-AAAA-NNNN est généré automatiquement. Statut initial : PLANIFIEE.")
    public ResponseEntity<ApiResponse<BonLivraisonResponse>> create(
            @PathVariable Long projectId,
            @RequestBody @Valid CreateBonLivraisonRequest request,
            Authentication auth) {
        Long userId = Long.parseLong(auth.getName());
        BonLivraison bon = commandUseCase.createBonLivraison(
                new BonLivraisonCommandUseCase.CreateBonLivraisonCommand(
                        projectId, request.fournisseurId(),
                        request.dateLivraisonPrevue(), request.notes(), userId));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Bon de livraison créé", mapper.toResponse(bon)));
    }

    @PutMapping("/livraisons/{id}")
    @PreAuthorize("hasAuthority('DELIVERY_WRITE')")
    @Operation(summary = "Modifier un bon de livraison",
               description = "Uniquement si statut PLANIFIEE.")
    public ResponseEntity<ApiResponse<BonLivraisonResponse>> update(
            @PathVariable Long id,
            @RequestBody @Valid UpdateBonLivraisonRequest request) {
        BonLivraison bon = commandUseCase.updateBonLivraison(
                new BonLivraisonCommandUseCase.UpdateBonLivraisonCommand(
                        id, request.fournisseurId(), request.dateLivraisonPrevue(), request.notes()));
        return ResponseEntity.ok(ApiResponse.success("Bon de livraison mis à jour", mapper.toResponse(bon)));
    }

    @PatchMapping("/livraisons/{id}/statut")
    @PreAuthorize("hasAuthority('DELIVERY_WRITE')")
    @Operation(summary = "Changer le statut d'un bon de livraison",
               description = "LIVREE ou PARTIELLE → mise à jour automatique du stock matériaux (quantiteRestante += quantiteRecue).")
    public ResponseEntity<ApiResponse<BonLivraisonResponse>> changeStatut(
            @PathVariable Long id,
            @RequestBody @Valid ChangeStatutLivraisonRequest request) {
        BonLivraison bon = commandUseCase.changeStatut(
                new BonLivraisonCommandUseCase.ChangeStatutCommand(
                        id, request.statut(), request.dateLivraisonReelle()));
        return ResponseEntity.ok(ApiResponse.success("Statut mis à jour", mapper.toResponse(bon)));
    }

    @DeleteMapping("/livraisons/{id}")
    @PreAuthorize("hasAuthority('DELIVERY_WRITE')")
    @Operation(summary = "Supprimer un bon de livraison",
               description = "Uniquement si statut PLANIFIEE.")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        commandUseCase.deleteBonLivraison(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/livraisons/{id}/lignes")
    @PreAuthorize("hasAuthority('DELIVERY_READ')")
    @Operation(summary = "Lignes d'un bon de livraison")
    public ResponseEntity<ApiResponse<List<LigneBonLivraisonResponse>>> getLignes(@PathVariable Long id) {
        List<LigneBonLivraisonResponse> lignes = queryUseCase.getLignes(id)
                .stream().map(mapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.success(lignes));
    }

    @PostMapping("/livraisons/{id}/lignes")
    @PreAuthorize("hasAuthority('DELIVERY_WRITE')")
    @Operation(summary = "Ajouter une ligne à un bon de livraison",
               description = "Uniquement si statut PLANIFIEE. materiauId optionnel (liaison avec stock).")
    public ResponseEntity<ApiResponse<LigneBonLivraisonResponse>> addLigne(
            @PathVariable Long id,
            @RequestBody @Valid CreateLigneBonLivraisonRequest request) {
        LigneBonLivraison ligne = commandUseCase.addLigne(
                new BonLivraisonCommandUseCase.AddLigneCommand(
                        id, request.materiauId(), request.referenceMateriau(),
                        request.description(), request.quantite(),
                        request.unite(), request.quantiteRecue()));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Ligne ajoutée", mapper.toResponse(ligne)));
    }

    @DeleteMapping("/livraisons/{id}/lignes/{ligneId}")
    @PreAuthorize("hasAuthority('DELIVERY_WRITE')")
    @Operation(summary = "Supprimer une ligne d'un bon de livraison",
               description = "Uniquement si le bon est en statut PLANIFIEE.")
    public ResponseEntity<Void> deleteLigne(
            @PathVariable Long id,
            @PathVariable Long ligneId) {
        commandUseCase.deleteLigne(id, ligneId);
        return ResponseEntity.noContent().build();
    }
}
