package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.port.in.WebhookUseCase;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.presentation.rest.dto.request.CreateWebhookRequest;
import com.menko.building.presentation.rest.dto.request.UpdateWebhookRequest;
import com.menko.building.presentation.rest.dto.response.ApiResponse;
import com.menko.building.presentation.rest.dto.response.PaginatedResponse;
import com.menko.building.presentation.rest.dto.response.WebhookDeliveryResponse;
import com.menko.building.presentation.rest.dto.response.WebhookResponse;
import com.menko.building.presentation.rest.mapper.WebhookMapper;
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
@RequestMapping("/api/v1/webhooks")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer")
@Tag(name = "Webhooks", description = "Gestion des webhooks sortants (HMAC-SHA256) et historique des livraisons")
public class WebhookController {

    private final WebhookUseCase webhookUseCase;
    private final WebhookMapper  webhookMapper;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary     = "Créer un webhook",
            description = "Enregistre un endpoint externe à notifier via HTTP POST signé HMAC-SHA256. Rôle requis : ADMIN."
    )
    public ResponseEntity<ApiResponse<WebhookResponse>> createWebhook(
            @Valid @RequestBody CreateWebhookRequest request,
            Authentication auth) {
        Long userId = Long.parseLong(auth.getName());
        var cmd = new WebhookUseCase.CreateWebhookCommand(
                request.name(), request.url(), request.events(), request.secret(), userId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Webhook créé",
                        webhookMapper.toResponse(webhookUseCase.createWebhook(cmd))));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Lister les webhooks", description = "Paginé. Rôle requis : ADMIN.")
    public ResponseEntity<ApiResponse<PaginatedResponse<WebhookResponse>>> listWebhooks(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = webhookUseCase.listWebhooks(
                new PageRequest(page, Math.min(size, PageRequest.MAX_SIZE), "createdAt", "DESC"));
        List<WebhookResponse> content = result.content().stream()
                .map(webhookMapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.success(new PaginatedResponse<>(
                content, result.page(), result.size(),
                result.totalElements(), result.totalPages(),
                result.first(), result.last())));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Détail d'un webhook", description = "Rôle requis : ADMIN.")
    public ResponseEntity<ApiResponse<WebhookResponse>> getWebhook(@PathVariable Long id) {
        return ResponseEntity.ok(
                ApiResponse.success(webhookMapper.toResponse(webhookUseCase.getWebhook(id))));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary     = "Modifier un webhook",
            description = "Tous les champs sont optionnels (patch partiel). Rôle requis : ADMIN."
    )
    public ResponseEntity<ApiResponse<WebhookResponse>> updateWebhook(
            @PathVariable Long id,
            @Valid @RequestBody UpdateWebhookRequest request) {
        var cmd = new WebhookUseCase.UpdateWebhookCommand(
                id, request.name(), request.url(), request.events(), request.secret(), request.active());
        return ResponseEntity.ok(ApiResponse.success("Webhook mis à jour",
                webhookMapper.toResponse(webhookUseCase.updateWebhook(cmd))));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Supprimer un webhook", description = "Supprime également l'historique des livraisons. Rôle requis : ADMIN.")
    public ResponseEntity<ApiResponse<Void>> deleteWebhook(@PathVariable Long id) {
        webhookUseCase.deleteWebhook(id);
        return ResponseEntity.ok(ApiResponse.success("Webhook supprimé"));
    }

    @PutMapping("/{id}/toggle")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Activer / désactiver un webhook", description = "Rôle requis : ADMIN.")
    public ResponseEntity<ApiResponse<Void>> toggleWebhook(
            @PathVariable Long id,
            @RequestParam boolean active) {
        webhookUseCase.toggleWebhook(id, active);
        return ResponseEntity.ok(ApiResponse.success(active ? "Webhook activé" : "Webhook désactivé"));
    }

    @GetMapping("/{id}/deliveries")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary     = "Historique des livraisons d'un webhook",
            description = "Paginé, trié par date décroissante. Rôle requis : ADMIN."
    )
    public ResponseEntity<ApiResponse<PaginatedResponse<WebhookDeliveryResponse>>> getDeliveries(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = webhookUseCase.getDeliveries(id,
                new PageRequest(page, Math.min(size, PageRequest.MAX_SIZE), "deliveredAt", "DESC"));
        List<WebhookDeliveryResponse> content = result.content().stream()
                .map(webhookMapper::toDeliveryResponse).toList();
        return ResponseEntity.ok(ApiResponse.success(new PaginatedResponse<>(
                content, result.page(), result.size(),
                result.totalElements(), result.totalPages(),
                result.first(), result.last())));
    }
}
