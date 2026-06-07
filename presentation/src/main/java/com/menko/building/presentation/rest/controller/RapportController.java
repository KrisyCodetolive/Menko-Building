package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.port.in.RapportUseCase;
import com.menko.building.domain.port.in.RapportUseCase.FormatRapport;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/rapports")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer")
@Tag(name = "Rapports & Exports", description = "Génération de rapports PDF, Excel et CSV par projet")
public class RapportController {

    private final RapportUseCase rapportUseCase;

    @GetMapping("/projets/{projectId}/avancement.{format}")
    @PreAuthorize("hasAnyAuthority('REPORT_EXPORT_PDF', 'REPORT_EXPORT_EXCEL')")
    @Operation(summary = "Rapport d'avancement d'un projet",
               description = "Format : pdf | xlsx | csv. Contient les phases, dates et % d'avancement.")
    public ResponseEntity<byte[]> avancement(
            @PathVariable Long projectId,
            @PathVariable String format) {
        FormatRapport fmt = parseFormat(format);
        byte[] data = rapportUseCase.genererRapportAvancement(projectId, fmt);
        return buildResponse(data, fmt, "rapport-avancement-" + projectId);
    }

    @GetMapping("/projets/{projectId}/materiaux.{format}")
    @PreAuthorize("hasAnyAuthority('REPORT_EXPORT_PDF', 'REPORT_EXPORT_EXCEL')")
    @Operation(summary = "Rapport matériaux d'un projet",
               description = "Format : pdf | xlsx | csv. Quantités déclarées, utilisées et restantes.")
    public ResponseEntity<byte[]> materiaux(
            @PathVariable Long projectId,
            @PathVariable String format) {
        FormatRapport fmt = parseFormat(format);
        byte[] data = rapportUseCase.genererRapportMateriaux(projectId, fmt);
        return buildResponse(data, fmt, "rapport-materiaux-" + projectId);
    }

    @GetMapping("/projets/{projectId}/livraisons.{format}")
    @PreAuthorize("hasAnyAuthority('REPORT_EXPORT_PDF', 'REPORT_EXPORT_EXCEL')")
    @Operation(summary = "Rapport livraisons d'un projet",
               description = "Format : pdf | xlsx | csv. Tous les bons de livraison du projet.")
    public ResponseEntity<byte[]> livraisons(
            @PathVariable Long projectId,
            @PathVariable String format) {
        FormatRapport fmt = parseFormat(format);
        byte[] data = rapportUseCase.genererRapportLivraisons(projectId, fmt);
        return buildResponse(data, fmt, "rapport-livraisons-" + projectId);
    }

    @GetMapping("/projets/{projectId}/financier.{format}")
    @PreAuthorize("hasAnyAuthority('REPORT_EXPORT_PDF', 'REPORT_EXPORT_EXCEL')")
    @Operation(summary = "Rapport financier d'un projet",
               description = "Format : pdf | xlsx | csv. Devis, factures et statuts de paiement.")
    public ResponseEntity<byte[]> financier(
            @PathVariable Long projectId,
            @PathVariable String format) {
        FormatRapport fmt = parseFormat(format);
        byte[] data = rapportUseCase.genererRapportFinancier(projectId, fmt);
        return buildResponse(data, fmt, "rapport-financier-" + projectId);
    }

    // --- helpers ---

    private FormatRapport parseFormat(String format) {
        return switch (format.toLowerCase()) {
            case "pdf"  -> FormatRapport.PDF;
            case "xlsx" -> FormatRapport.XLSX;
            case "csv"  -> FormatRapport.CSV;
            default     -> throw new IllegalArgumentException("Format non supporté : " + format + ". Utilisez pdf, xlsx ou csv.");
        };
    }

    private ResponseEntity<byte[]> buildResponse(byte[] data, FormatRapport format, String baseName) {
        MediaType mediaType = switch (format) {
            case PDF  -> MediaType.APPLICATION_PDF;
            case XLSX -> MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            case CSV  -> MediaType.parseMediaType("text/csv;charset=UTF-8");
        };
        String extension = switch (format) {
            case PDF  -> ".pdf";
            case XLSX -> ".xlsx";
            case CSV  -> ".csv";
        };
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);
        headers.setContentDisposition(
                ContentDisposition.attachment().filename(baseName + extension).build());
        return ResponseEntity.ok().headers(headers).body(data);
    }
}
