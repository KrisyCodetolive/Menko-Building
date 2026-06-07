package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.model.Notification;
import com.menko.building.domain.port.in.NotificationCommandUseCase;
import com.menko.building.domain.port.in.NotificationQueryUseCase;
import com.menko.building.domain.port.out.SseSubscriptionPort;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.presentation.rest.dto.response.ApiResponse;
import com.menko.building.presentation.rest.dto.response.NotificationResponse;
import com.menko.building.presentation.rest.dto.response.PaginatedResponse;
import com.menko.building.presentation.rest.mapper.NotificationDtoMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer")
@Tag(name = "Notifications", description = "Notifications in-app et flux SSE temps réel")
public class NotificationController {

    private final NotificationCommandUseCase commandUseCase;
    private final NotificationQueryUseCase   queryUseCase;
    private final NotificationDtoMapper      mapper;
    private final SseSubscriptionPort        sseSubscriptionPort;

    @GetMapping
    @PreAuthorize("hasAuthority('NOTIFICATION_READ')")
    @Operation(summary = "Liste des notifications de l'utilisateur connecté",
               description = "Filtrable par ?lue=true|false. Triées par date décroissante.")
    public ResponseEntity<ApiResponse<PaginatedResponse<NotificationResponse>>> list(
            @RequestParam(required = false) Boolean lue,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication auth) {
        Long userId = Long.parseLong(auth.getName());
        PageResult<Notification> result = queryUseCase.listByUser(userId, lue, PageRequest.of(page, size));
        PaginatedResponse<NotificationResponse> response = new PaginatedResponse<>(
                result.content().stream().map(mapper::toResponse).toList(),
                result.page(), result.size(), result.totalElements(),
                result.totalPages(), result.first(), result.last());
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/count-unread")
    @PreAuthorize("hasAuthority('NOTIFICATION_READ')")
    @Operation(summary = "Nombre de notifications non lues de l'utilisateur connecté")
    public ResponseEntity<ApiResponse<Map<String, Long>>> countUnread(Authentication auth) {
        Long userId = Long.parseLong(auth.getName());
        long count = queryUseCase.countUnread(userId);
        return ResponseEntity.ok(ApiResponse.success(Map.of("unread", count)));
    }

    @PatchMapping("/{id}/lire")
    @PreAuthorize("hasAuthority('NOTIFICATION_READ')")
    @Operation(summary = "Marquer une notification comme lue")
    public ResponseEntity<ApiResponse<Void>> marquerLue(
            @PathVariable Long id,
            Authentication auth) {
        Long userId = Long.parseLong(auth.getName());
        commandUseCase.marquerLue(id, userId);
        return ResponseEntity.ok(ApiResponse.success("Notification marquée comme lue", null));
    }

    @PatchMapping("/lire-tout")
    @PreAuthorize("hasAuthority('NOTIFICATION_READ')")
    @Operation(summary = "Marquer toutes les notifications de l'utilisateur comme lues")
    public ResponseEntity<ApiResponse<Void>> marquerToutesLues(Authentication auth) {
        Long userId = Long.parseLong(auth.getName());
        commandUseCase.marquerToutesLues(userId);
        return ResponseEntity.ok(ApiResponse.success("Toutes les notifications marquées comme lues", null));
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @PreAuthorize("hasAuthority('NOTIFICATION_READ')")
    @Operation(summary = "Flux SSE — notifications temps réel",
               description = "Connexion SSE persistante. Événement 'notification' envoyé à chaque nouvelle alerte.")
    public SseEmitter stream(Authentication auth) {
        Long userId = Long.parseLong(auth.getName());
        return (SseEmitter) sseSubscriptionPort.subscribe(userId);
    }
}
