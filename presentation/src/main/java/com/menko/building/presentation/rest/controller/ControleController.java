package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.model.ControleMateriau;
import com.menko.building.domain.port.in.ControleCommandUseCase;
import com.menko.building.domain.port.in.ControleQueryUseCase;
import com.menko.building.presentation.rest.dto.request.CreateControleRequest;
import com.menko.building.presentation.rest.dto.request.UpdateControleRequest;
import com.menko.building.presentation.rest.dto.response.ApiResponse;
import com.menko.building.presentation.rest.dto.response.ControleMateriauResponse;
import com.menko.building.presentation.rest.mapper.ControleDtoMapper;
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
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer")
@Tag(name = "Contrôles matériaux", description = "Enregistrement des contrôles qualité matériaux par projet")
public class ControleController {

    private final ControleCommandUseCase controleCommandUseCase;
    private final ControleQueryUseCase   controleQueryUseCase;
    private final ControleDtoMapper      controleDtoMapper;

    @GetMapping("/projects/{projectId}/controles")
    @PreAuthorize("hasAuthority('MATERIAL_READ')")
    @Operation(summary = "Liste des contrôles d'un projet")
    public ResponseEntity<ApiResponse<List<ControleMateriauResponse>>> getControles(
            @PathVariable Long projectId) {
        List<ControleMateriauResponse> result = controleQueryUseCase.getProjectControles(projectId)
                .stream().map(controleDtoMapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/controles/{id}")
    @PreAuthorize("hasAuthority('MATERIAL_READ')")
    @Operation(summary = "Détail d'un contrôle")
    public ResponseEntity<ApiResponse<ControleMateriauResponse>> getControle(@PathVariable Long id) {
        ControleMateriau controle = controleQueryUseCase.getControleById(id);
        return ResponseEntity.ok(ApiResponse.success(controleDtoMapper.toResponse(controle)));
    }

    @PostMapping("/projects/{projectId}/controles")
    @PreAuthorize("hasAuthority('MATERIAL_CONTROL_WRITE')")
    @Operation(summary = "Enregistrer un contrôle de matériau")
    public ResponseEntity<ApiResponse<ControleMateriauResponse>> createControle(
            @PathVariable Long projectId,
            @RequestBody @Valid CreateControleRequest request) {
        ControleMateriau controle = controleCommandUseCase.createControle(
                new ControleCommandUseCase.CreateControleCommand(
                        projectId,
                        request.materiauId(),
                        request.controleurId(),
                        request.typeMateriau(),
                        request.dateControle(),
                        request.observations(),
                        request.statut()
                ));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Contrôle enregistré", controleDtoMapper.toResponse(controle)));
    }

    @PutMapping("/controles/{id}")
    @PreAuthorize("hasAuthority('MATERIAL_CONTROL_WRITE')")
    @Operation(summary = "Mettre à jour un contrôle")
    public ResponseEntity<ApiResponse<ControleMateriauResponse>> updateControle(
            @PathVariable Long id,
            @RequestBody @Valid UpdateControleRequest request) {
        ControleMateriau controle = controleCommandUseCase.updateControle(
                new ControleCommandUseCase.UpdateControleCommand(
                        id,
                        request.typeMateriau(),
                        request.dateControle(),
                        request.observations(),
                        request.statut()
                ));
        return ResponseEntity.ok(ApiResponse.success("Contrôle mis à jour", controleDtoMapper.toResponse(controle)));
    }

    @GetMapping("/controles/{id}/export/pdf")
    @PreAuthorize("hasAuthority('REPORT_EXPORT_PDF')")
    @Operation(summary = "Exporter le rapport de contrôle en PDF")
    public ResponseEntity<byte[]> exportPdf(@PathVariable Long id) {
        byte[] pdf = controleQueryUseCase.exportControlePdf(id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(
                ContentDisposition.attachment().filename("controle-" + id + ".pdf").build());
        return ResponseEntity.ok().headers(headers).body(pdf);
    }
}
