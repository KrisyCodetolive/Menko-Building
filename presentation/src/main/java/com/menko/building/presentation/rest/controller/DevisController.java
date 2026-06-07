package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.model.Devis;
import com.menko.building.domain.model.Project;
import com.menko.building.domain.port.in.DevisCommandUseCase;
import com.menko.building.domain.port.in.DevisQueryUseCase;
import com.menko.building.domain.port.in.ProjectQueryUseCase;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.presentation.rest.dto.request.CreateDevisRequest;
import com.menko.building.presentation.rest.dto.request.UpdateDevisRequest;
import com.menko.building.presentation.rest.dto.request.UpdateDevisStatutRequest;
import com.menko.building.presentation.rest.dto.response.*;
import com.menko.building.presentation.rest.mapper.DevisDtoMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/devis")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer")
@Tag(name = "Devis", description = "Gestion des devis et workflow de validation")
public class DevisController {

    private final DevisQueryUseCase   devisQueryUseCase;
    private final DevisCommandUseCase devisCommandUseCase;
    private final ProjectQueryUseCase projectQueryUseCase;
    private final DevisDtoMapper      devisDtoMapper;

    @GetMapping
    @PreAuthorize("hasAuthority('PROJECT_READ')")
    @Operation(summary = "Liste des devis",
               description = "Filtrables par projectId et statut (BROUILLON, ENVOYE, VALIDE, REFUSE).")
    public ResponseEntity<ApiResponse<PaginatedResponse<DevisResponse>>> listDevis(
            @RequestParam(required = false) Long   projectId,
            @RequestParam(required = false) String statut,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {

        PageResult<Devis> result = devisQueryUseCase.listDevis(
                new DevisQueryUseCase.DevisFilter(projectId, statut),
                new PageRequest(page, Math.min(size, PageRequest.MAX_SIZE), "createdAt", "DESC")
        );
        List<DevisResponse> content = result.content().stream()
                .map(devisDtoMapper::toResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(new PaginatedResponse<>(
                content, result.page(), result.size(),
                result.totalElements(), result.totalPages(),
                result.first(), result.last()
        )));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PROJECT_READ')")
    @Operation(summary = "Détail d'un devis")
    public ResponseEntity<ApiResponse<DevisResponse>> getDevis(@PathVariable Long id) {
        Devis devis = devisQueryUseCase.getDevisById(id);
        return ResponseEntity.ok(ApiResponse.success(devisDtoMapper.toResponse(devis)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('DEVIS_WRITE')")
    @Operation(summary = "Créer un devis", description = "Statut initial : BROUILLON. TTC calculé automatiquement.")
    public ResponseEntity<ApiResponse<DevisResponse>> createDevis(
            @RequestBody @Valid CreateDevisRequest request,
            Authentication auth) {

        Long userId = Long.parseLong(auth.getName());
        Devis devis = devisCommandUseCase.createDevis(new DevisCommandUseCase.CreateDevisCommand(
                request.projectId(),
                request.clientName(),
                request.description(),
                request.montantHt(),
                request.tauxTva(),
                userId
        ));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Devis créé avec succès", devisDtoMapper.toResponse(devis)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('DEVIS_WRITE')")
    @Operation(summary = "Modifier un devis", description = "Uniquement si statut BROUILLON.")
    public ResponseEntity<ApiResponse<DevisResponse>> updateDevis(
            @PathVariable Long id,
            @RequestBody @Valid UpdateDevisRequest request) {

        Devis devis = devisCommandUseCase.updateDevis(new DevisCommandUseCase.UpdateDevisCommand(
                id,
                request.clientName(),
                request.description(),
                request.montantHt(),
                request.tauxTva()
        ));
        return ResponseEntity.ok(ApiResponse.success("Devis mis à jour", devisDtoMapper.toResponse(devis)));
    }

    @PatchMapping("/{id}/statut")
    @PreAuthorize("hasAuthority('DEVIS_VALIDATE')")
    @Operation(summary = "Changer le statut d'un devis",
               description = "Transitions autorisées : BROUILLON→ENVOYE, ENVOYE→VALIDE, ENVOYE→REFUSE.")
    public ResponseEntity<ApiResponse<DevisResponse>> updateStatut(
            @PathVariable Long id,
            @RequestBody @Valid UpdateDevisStatutRequest request) {

        Devis devis = devisCommandUseCase.updateStatut(id, request.statut());
        return ResponseEntity.ok(ApiResponse.success("Statut mis à jour", devisDtoMapper.toResponse(devis)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('DEVIS_WRITE')")
    @Operation(summary = "Supprimer un devis", description = "Uniquement si statut BROUILLON.")
    public ResponseEntity<Void> deleteDevis(@PathVariable Long id) {
        devisCommandUseCase.deleteDevis(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/export/pdf")
    @PreAuthorize("hasAuthority('REPORT_EXPORT_PDF')")
    @Operation(summary = "Exporter un devis en PDF")
    public ResponseEntity<byte[]> exportPdf(
            @PathVariable Long id,
            Authentication auth) {

        Long userId = Long.parseLong(auth.getName());
        Devis devis = devisQueryUseCase.getDevisById(id);
        Project project = projectQueryUseCase.getProjectById(devis.getProjectId(), userId, false);
        byte[] pdf = devisQueryUseCase.exportToPdf(id, project.getName(), project.getLocation());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename("devis-" + devis.getDevisNumber() + ".pdf")
                        .build());
        return ResponseEntity.ok().headers(headers).body(pdf);
    }
}
