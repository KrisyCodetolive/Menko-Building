package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.model.Facture;
import com.menko.building.domain.model.Paiement;
import com.menko.building.domain.model.Project;
import com.menko.building.domain.port.in.FactureCommandUseCase;
import com.menko.building.domain.port.in.FactureQueryUseCase;
import com.menko.building.domain.port.in.ProjectQueryUseCase;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.presentation.rest.dto.request.AddPaiementRequest;
import com.menko.building.presentation.rest.dto.response.*;
import com.menko.building.presentation.rest.mapper.FactureDtoMapper;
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
@RequestMapping("/api/v1/factures")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer")
@Tag(name = "Factures", description = "Génération de factures et suivi des paiements")
public class FactureController {

    private final FactureQueryUseCase   factureQueryUseCase;
    private final FactureCommandUseCase factureCommandUseCase;
    private final ProjectQueryUseCase   projectQueryUseCase;
    private final FactureDtoMapper      factureDtoMapper;

    @GetMapping
    @PreAuthorize("hasAuthority('PROJECT_READ')")
    @Operation(summary = "Liste des factures",
               description = "Filtrables par projectId, devisId et statutPaiement (ATTENTE, PARTIEL, PAYE).")
    public ResponseEntity<ApiResponse<PaginatedResponse<FactureResponse>>> listFactures(
            @RequestParam(required = false) Long   projectId,
            @RequestParam(required = false) Long   devisId,
            @RequestParam(required = false) String statutPaiement,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {

        PageResult<Facture> result = factureQueryUseCase.listFactures(
                new FactureQueryUseCase.FactureFilter(projectId, devisId, statutPaiement),
                new PageRequest(page, Math.min(size, PageRequest.MAX_SIZE), "createdAt", "DESC")
        );
        List<FactureResponse> content = result.content().stream()
                .map(factureDtoMapper::toResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(new PaginatedResponse<>(
                content, result.page(), result.size(),
                result.totalElements(), result.totalPages(),
                result.first(), result.last()
        )));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PROJECT_READ')")
    @Operation(summary = "Détail d'une facture")
    public ResponseEntity<ApiResponse<FactureResponse>> getFacture(@PathVariable Long id) {
        Facture facture = factureQueryUseCase.getFactureById(id);
        return ResponseEntity.ok(ApiResponse.success(factureDtoMapper.toResponse(facture)));
    }

    @PostMapping("/from-devis/{devisId}")
    @PreAuthorize("hasAuthority('FACTURE_GENERATE')")
    @Operation(summary = "Générer une facture depuis un devis validé",
               description = "Le devis doit être au statut VALIDE. Une seule facture par devis.")
    public ResponseEntity<ApiResponse<FactureResponse>> createFromDevis(
            @PathVariable Long devisId,
            Authentication auth) {

        Long userId = Long.parseLong(auth.getName());
        Facture facture = factureCommandUseCase.createFromDevis(devisId, userId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Facture générée avec succès", factureDtoMapper.toResponse(facture)));
    }

    @PostMapping("/{id}/paiements")
    @PreAuthorize("hasAuthority('FACTURE_GENERATE')")
    @Operation(summary = "Enregistrer un paiement",
               description = "Mise à jour automatique du statut ATTENTE→PARTIEL→PAYE selon le cumul.")
    public ResponseEntity<ApiResponse<PaiementResponse>> addPaiement(
            @PathVariable Long id,
            @RequestBody @Valid AddPaiementRequest request,
            Authentication auth) {

        Long userId = Long.parseLong(auth.getName());
        Paiement paiement = factureCommandUseCase.addPaiement(new FactureCommandUseCase.AddPaiementCommand(
                id,
                request.montant(),
                request.datePaiement(),
                request.reference(),
                userId
        ));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Paiement enregistré", factureDtoMapper.toResponse(paiement)));
    }

    @GetMapping("/{id}/paiements")
    @PreAuthorize("hasAuthority('PROJECT_READ')")
    @Operation(summary = "Liste des paiements d'une facture")
    public ResponseEntity<ApiResponse<List<PaiementResponse>>> getPaiements(@PathVariable Long id) {
        List<PaiementResponse> paiements = factureQueryUseCase.getPaiementsByFacture(id).stream()
                .map(factureDtoMapper::toResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(paiements));
    }

    @GetMapping("/{id}/export/pdf")
    @PreAuthorize("hasAuthority('REPORT_EXPORT_PDF')")
    @Operation(summary = "Exporter une facture en PDF")
    public ResponseEntity<byte[]> exportPdf(
            @PathVariable Long id,
            Authentication auth) {

        Long userId = Long.parseLong(auth.getName());
        Facture facture = factureQueryUseCase.getFactureById(id);
        Project project = projectQueryUseCase.getProjectById(facture.getProjectId(), userId, false);
        byte[] pdf = factureQueryUseCase.exportToPdf(id, project.getName(), project.getLocation());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename("facture-" + facture.getFactureNumber() + ".pdf")
                        .build());
        return ResponseEntity.ok().headers(headers).body(pdf);
    }
}
