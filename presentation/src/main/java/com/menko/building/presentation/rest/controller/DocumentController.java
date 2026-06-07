package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.model.Document;
import com.menko.building.domain.port.in.DocumentDownloadUseCase;
import com.menko.building.domain.port.in.DocumentQueryUseCase;
import com.menko.building.domain.port.in.DocumentUploadUseCase;
import com.menko.building.presentation.rest.dto.response.*;
import com.menko.building.presentation.rest.mapper.DocumentDtoMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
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
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer")
@Tag(name = "Documents", description = "Gestion des documents techniques et topographiques")
public class DocumentController {

    private final DocumentUploadUseCase  documentUploadUseCase;
    private final DocumentQueryUseCase   documentQueryUseCase;
    private final DocumentDownloadUseCase documentDownloadUseCase;
    private final DocumentDtoMapper      documentDtoMapper;

    // ===== Upload =====

    @PostMapping(value = "/api/v1/projects/{projectId}/documents",
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('DOCUMENT_UPLOAD')")
    @Operation(summary = "Uploader un document",
               description = "Types autorisés : PLAN_MISSION, CARTE_SITE, EXTRAIT_TOPO, COTATION, RELEVE_TECHNIQUE. " +
                             "Formats acceptés : PDF, JPEG, PNG, GIF, WebP, DWG.")
    public ResponseEntity<ApiResponse<DocumentResponse>> uploadDocument(
            @PathVariable Long projectId,
            @RequestPart("file") MultipartFile file,
            @RequestParam String documentType,
            @RequestParam(required = false) Long parentDocumentId,
            Authentication authentication) throws IOException {

        Long userId = Long.parseLong(authentication.getName());

        Document document = documentUploadUseCase.uploadDocument(
                new DocumentUploadUseCase.UploadCommand(
                        projectId,
                        file.getOriginalFilename(),
                        file.getContentType(),
                        file.getSize(),
                        file.getInputStream(),
                        documentType,
                        userId,
                        parentDocumentId
                )
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Document uploadé avec succès",
                        documentDtoMapper.toResponse(document)));
    }

    // ===== Liste par projet =====

    @GetMapping("/api/v1/projects/{projectId}/documents")
    @PreAuthorize("hasAuthority('DOCUMENT_READ')")
    @Operation(summary = "Liste des documents d'un projet")
    public ResponseEntity<ApiResponse<List<DocumentSummaryResponse>>> listByProject(
            @PathVariable Long projectId) {

        List<DocumentSummaryResponse> documents = documentQueryUseCase.listByProject(projectId)
                .stream()
                .map(documentDtoMapper::toSummaryResponse)
                .toList();

        return ResponseEntity.ok(ApiResponse.success(documents));
    }

    // ===== Détail =====

    @GetMapping("/api/v1/documents/{id}")
    @PreAuthorize("hasAuthority('DOCUMENT_READ')")
    @Operation(summary = "Détail d'un document")
    public ResponseEntity<ApiResponse<DocumentResponse>> getDocument(@PathVariable Long id) {
        Document document = documentQueryUseCase.getById(id);
        return ResponseEntity.ok(ApiResponse.success(documentDtoMapper.toResponse(document)));
    }

    // ===== Génération token de téléchargement =====

    @PostMapping("/api/v1/documents/{id}/download-token")
    @PreAuthorize("hasAuthority('DOCUMENT_READ')")
    @Operation(summary = "Générer un token de téléchargement temporaire",
               description = "Token à usage unique, valide 30 minutes.")
    public ResponseEntity<ApiResponse<DocumentDownloadTokenResponse>> generateDownloadToken(
            @PathVariable Long id,
            Authentication authentication) {

        Long userId = Long.parseLong(authentication.getName());
        DocumentDownloadUseCase.DownloadTokenResult result =
                documentDownloadUseCase.generateDownloadToken(id, userId);

        return ResponseEntity.ok(ApiResponse.success(
                new DocumentDownloadTokenResponse(id, result.token(), result.expiresAt())
        ));
    }

    // ===== Téléchargement par token (endpoint public — le token est la credential) =====

    @GetMapping("/api/v1/documents/download")
    @Operation(summary = "Télécharger un document via token temporaire",
               description = "Endpoint public. Le token est à usage unique et expire après 30 minutes.")
    public ResponseEntity<Resource> download(@RequestParam String token) {
        DocumentDownloadUseCase.DownloadResult result = documentDownloadUseCase.download(token);
        Document doc = result.document();

        String contentType = doc.getMimeType() != null
                ? doc.getMimeType()
                : MediaType.APPLICATION_OCTET_STREAM_VALUE;

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + sanitizeFilename(doc.getOriginalName()) + "\"")
                .body(new InputStreamResource(result.content()));
    }

    // ===== Suppression =====

    @DeleteMapping("/api/v1/documents/{id}")
    @PreAuthorize("hasAuthority('DOCUMENT_DELETE')")
    @Operation(summary = "Supprimer un document")
    public ResponseEntity<ApiResponse<Void>> deleteDocument(
            @PathVariable Long id,
            Authentication authentication) {

        Long userId = Long.parseLong(authentication.getName());
        documentUploadUseCase.deleteDocument(id, userId);
        return ResponseEntity.ok(ApiResponse.success("Document supprimé avec succès"));
    }

    // ===== Helper =====

    private String sanitizeFilename(String name) {
        if (name == null) return "document";
        // Supprime les caractères qui pourraient injecter des headers HTTP
        return name.replaceAll("[\"\\\\;\r\n]", "_");
    }
}
