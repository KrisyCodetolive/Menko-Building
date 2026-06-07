package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.port.in.AuditLogQueryUseCase;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.presentation.rest.dto.response.ApiResponse;
import com.menko.building.presentation.rest.dto.response.AuditLogResponse;
import com.menko.building.presentation.rest.dto.response.PaginatedResponse;
import com.menko.building.presentation.rest.mapper.AuditDtoMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/audit")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer")
@Tag(name = "Audit & Traçabilité", description = "Journal des actions et événements de sécurité")
public class AuditController {

    private final AuditLogQueryUseCase auditLogQueryUseCase;
    private final AuditDtoMapper       auditDtoMapper;

    @GetMapping("/logs")
    @PreAuthorize("hasAuthority('AUDIT_LOG_READ')")
    @Operation(
            summary     = "Journal d'audit global",
            description = "Paginé, filtrable par userId, entityType, action, plage de dates et succès. Rôle requis : AUDIT_LOG_READ (ADMIN uniquement)."
    )
    public ResponseEntity<ApiResponse<PaginatedResponse<AuditLogResponse>>> listAuditLogs(
            @Parameter(description = "Filtrer par ID utilisateur") @RequestParam(required = false) Long    userId,
            @Parameter(description = "Filtrer par type d'entité (ex: Project, User)") @RequestParam(required = false) String  entityType,
            @Parameter(description = "Filtrer par action (ex: PROJECT_CREATED)") @RequestParam(required = false) String  action,
            @Parameter(description = "Date début ISO-8601 (ex: 2025-01-15T00:00:00Z)") @RequestParam(required = false) String  dateFrom,
            @Parameter(description = "Date fin ISO-8601 (ex: 2025-01-31T23:59:59Z)") @RequestParam(required = false) String  dateTo,
            @Parameter(description = "Filtrer par résultat (true=succès, false=échec)") @RequestParam(required = false) Boolean success,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {

        Instant from = parseInstant(dateFrom, "dateFrom");
        Instant to   = parseInstant(dateTo,   "dateTo");

        var result = auditLogQueryUseCase.listAuditLogs(
                new AuditLogQueryUseCase.AuditFilter(userId, entityType, action, from, to, success),
                new PageRequest(page, Math.min(size, PageRequest.MAX_SIZE), "createdAt", "DESC")
        );
        List<AuditLogResponse> content = result.content().stream()
                .map(auditDtoMapper::toResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(new PaginatedResponse<>(
                content, result.page(), result.size(),
                result.totalElements(), result.totalPages(),
                result.first(), result.last()
        )));
    }

    @GetMapping("/users/{userId}/login-history")
    @PreAuthorize("hasAuthority('AUDIT_LOG_READ')")
    @Operation(
            summary     = "Historique de connexions d'un utilisateur",
            description = "Retourne les événements LOGIN et LOGIN_FAILED pour un utilisateur donné. Rôle requis : AUDIT_LOG_READ."
    )
    public ResponseEntity<ApiResponse<PaginatedResponse<AuditLogResponse>>> getLoginHistory(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {

        var result = auditLogQueryUseCase.findLoginHistoryByUserId(
                userId,
                new PageRequest(page, Math.min(size, PageRequest.MAX_SIZE), "createdAt", "DESC")
        );
        List<AuditLogResponse> content = result.content().stream()
                .map(auditDtoMapper::toResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(new PaginatedResponse<>(
                content, result.page(), result.size(),
                result.totalElements(), result.totalPages(),
                result.first(), result.last()
        )));
    }

    private Instant parseInstant(String value, String paramName) {
        if (value == null) return null;
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Format invalide pour " + paramName + " — attendu ISO-8601, ex: 2025-01-15T10:30:00Z");
        }
    }
}
