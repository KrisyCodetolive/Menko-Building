package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.model.DQEVersion;
import com.menko.building.domain.model.LigneDQE;
import com.menko.building.domain.model.Project;
import com.menko.building.domain.port.in.DQECommandUseCase;
import com.menko.building.domain.port.in.DQEQueryUseCase;
import com.menko.building.domain.port.in.ProjectQueryUseCase;
import com.menko.building.presentation.rest.dto.request.AddLigneRequest;
import com.menko.building.presentation.rest.dto.request.CreateDQERequest;
import com.menko.building.presentation.rest.dto.request.UpdateLigneRequest;
import com.menko.building.presentation.rest.dto.response.ApiResponse;
import com.menko.building.presentation.rest.dto.response.DQEVersionResponse;
import com.menko.building.presentation.rest.dto.response.LigneDQEResponse;
import com.menko.building.presentation.rest.mapper.DQEDtoMapper;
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
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/dqe")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer")
@Tag(name = "DQE", description = "Détail Quantitatif Estimatif — lignes, budget, import/export Excel")
public class DQEController {

    private final DQEQueryUseCase     dqeQueryUseCase;
    private final DQECommandUseCase   dqeCommandUseCase;
    private final ProjectQueryUseCase projectQueryUseCase;
    private final DQEDtoMapper        dqeDtoMapper;

    @GetMapping("/current")
    @PreAuthorize("hasAuthority('DQE_READ')")
    @Operation(summary = "DQE courante d'un projet", description = "Retourne la version active (isCurrent=true).")
    public ResponseEntity<ApiResponse<DQEVersionResponse>> getCurrent(
            @RequestParam Long projectId) {

        DQEVersion version = dqeQueryUseCase.getCurrentDQE(projectId);
        return ResponseEntity.ok(ApiResponse.success(dqeDtoMapper.toResponse(version)));
    }

    @GetMapping("/history")
    @PreAuthorize("hasAuthority('DQE_READ')")
    @Operation(summary = "Historique des versions DQE d'un projet")
    public ResponseEntity<ApiResponse<List<DQEVersionResponse>>> getHistory(
            @RequestParam Long projectId) {

        List<DQEVersionResponse> history = dqeQueryUseCase.getDQEHistory(projectId).stream()
                .map(dqeDtoMapper::toResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(history));
    }

    @GetMapping("/{versionId}")
    @PreAuthorize("hasAuthority('DQE_READ')")
    @Operation(summary = "Détail d'une version DQE")
    public ResponseEntity<ApiResponse<DQEVersionResponse>> getVersion(@PathVariable Long versionId) {
        DQEVersion version = dqeQueryUseCase.getDQEVersionById(versionId);
        return ResponseEntity.ok(ApiResponse.success(dqeDtoMapper.toResponse(version)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('DQE_WRITE')")
    @Operation(summary = "Créer ou réviser la DQE d'un projet",
               description = "Crée une nouvelle version (incrémentée). L'ancienne version est désactivée.")
    public ResponseEntity<ApiResponse<DQEVersionResponse>> createOrRevise(
            @RequestBody @Valid CreateDQERequest request,
            Authentication auth) {

        Long userId = Long.parseLong(auth.getName());
        DQEVersion version = dqeCommandUseCase.createOrRevise(new DQECommandUseCase.CreateDQECommand(
                request.projectId(),
                request.notes(),
                userId
        ));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("DQE créée", dqeDtoMapper.toResponse(version)));
    }

    @PostMapping("/{versionId}/lignes")
    @PreAuthorize("hasAuthority('DQE_WRITE')")
    @Operation(summary = "Ajouter une ligne DQE", description = "Le budget total est recalculé automatiquement.")
    public ResponseEntity<ApiResponse<LigneDQEResponse>> addLigne(
            @PathVariable Long versionId,
            @RequestBody @Valid AddLigneRequest request) {

        LigneDQE ligne = dqeCommandUseCase.addLigne(new DQECommandUseCase.AddLigneCommand(
                versionId,
                request.reference(),
                request.description(),
                request.quantiteEstimee(),
                request.unite(),
                request.prixUnitaire(),
                request.ordre()
        ));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Ligne ajoutée", dqeDtoMapper.toResponse(ligne)));
    }

    @PutMapping("/lignes/{ligneId}")
    @PreAuthorize("hasAuthority('DQE_WRITE')")
    @Operation(summary = "Modifier une ligne DQE", description = "Le budget total est recalculé automatiquement.")
    public ResponseEntity<ApiResponse<LigneDQEResponse>> updateLigne(
            @PathVariable Long ligneId,
            @RequestBody @Valid UpdateLigneRequest request) {

        LigneDQE ligne = dqeCommandUseCase.updateLigne(new DQECommandUseCase.UpdateLigneCommand(
                ligneId,
                request.reference(),
                request.description(),
                request.quantiteEstimee(),
                request.unite(),
                request.prixUnitaire(),
                request.ordre()
        ));
        return ResponseEntity.ok(ApiResponse.success("Ligne mise à jour", dqeDtoMapper.toResponse(ligne)));
    }

    @DeleteMapping("/lignes/{ligneId}")
    @PreAuthorize("hasAuthority('DQE_WRITE')")
    @Operation(summary = "Supprimer une ligne DQE")
    public ResponseEntity<Void> deleteLigne(@PathVariable Long ligneId) {
        dqeCommandUseCase.deleteLigne(ligneId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{versionId}/export/excel")
    @PreAuthorize("hasAuthority('DQE_READ')")
    @Operation(summary = "Exporter la DQE en Excel (.xlsx)")
    public ResponseEntity<byte[]> exportExcel(
            @PathVariable Long versionId,
            Authentication auth) {

        Long userId = Long.parseLong(auth.getName());
        DQEVersion version = dqeQueryUseCase.getDQEVersionById(versionId);
        Project project = projectQueryUseCase.getProjectById(version.getProjectId(), userId, false);
        byte[] excel = dqeQueryUseCase.exportToExcel(versionId, project.getName());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename("dqe-v" + version.getVersionNumber() + ".xlsx")
                        .build());
        return ResponseEntity.ok().headers(headers).body(excel);
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('DQE_WRITE')")
    @Operation(summary = "Importer une DQE depuis un fichier Excel",
               description = "Crée une nouvelle version DQE à partir du fichier .xlsx. Format attendu : celui de l'export.")
    public ResponseEntity<ApiResponse<DQEVersionResponse>> importFromExcel(
            @RequestParam Long projectId,
            @RequestPart("file") MultipartFile file,
            Authentication auth) {

        Long userId = Long.parseLong(auth.getName());
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new RuntimeException("Impossible de lire le fichier Excel uploadé", e);
        }
        DQEVersion version = dqeCommandUseCase.importFromExcel(
                new DQECommandUseCase.ImportDQEFromExcelCommand(projectId, data, userId)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("DQE importée depuis Excel", dqeDtoMapper.toResponse(version)));
    }
}
