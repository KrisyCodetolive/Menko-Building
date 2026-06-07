package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.model.User;
import com.menko.building.domain.port.in.UserCommandUseCase;
import com.menko.building.domain.port.in.UserQueryUseCase;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;
import com.menko.building.presentation.rest.dto.request.CreateUserRequest;
import com.menko.building.presentation.rest.dto.request.UpdateUserRequest;
import com.menko.building.presentation.rest.dto.response.*;
import com.menko.building.presentation.rest.mapper.AuditDtoMapper;
import com.menko.building.presentation.rest.mapper.UserDtoMapper;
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
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer")
@Tag(name = "Utilisateurs", description = "Gestion des comptes utilisateurs (ADMIN)")
public class UserController {

    private final UserQueryUseCase   userQueryUseCase;
    private final UserCommandUseCase userCommandUseCase;
    private final UserDtoMapper      userDtoMapper;
    private final AuditDtoMapper     auditDtoMapper;

    // ===== Profil courant =====

    @GetMapping("/me")
    @Operation(summary = "Mon profil", description = "Retourne le profil de l'utilisateur authentifié")
    public ResponseEntity<ApiResponse<UserResponse>> getMe(Authentication authentication) {
        Long userId = Long.valueOf(authentication.getName());
        User user = userQueryUseCase.getCurrentUser(userId);
        return ResponseEntity.ok(ApiResponse.success(userDtoMapper.toResponse(user)));
    }

    // ===== CRUD utilisateurs (ADMIN) =====

    @GetMapping
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @Operation(summary = "Liste des utilisateurs", description = "Paginée, filtrable par search et active")
    public ResponseEntity<ApiResponse<PaginatedResponse<UserResponse>>> listUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {

        PageResult<User> result = userQueryUseCase.listUsers(
                new UserQueryUseCase.UserFilter(search, active),
                new PageRequest(page, Math.min(size, PageRequest.MAX_SIZE), "createdAt", "DESC")
        );
        List<UserResponse> content = result.content().stream()
                .map(userDtoMapper::toResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(new PaginatedResponse<>(
                content, result.page(), result.size(),
                result.totalElements(), result.totalPages(),
                result.first(), result.last()
        )));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @Operation(summary = "Détail d'un utilisateur", description = "Accès ADMIN uniquement")
    public ResponseEntity<ApiResponse<UserResponse>> getUserById(@PathVariable Long id) {
        User user = userQueryUseCase.getUserById(id);
        return ResponseEntity.ok(ApiResponse.success(userDtoMapper.toResponse(user)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @Operation(summary = "Créer un utilisateur", description = "Crée un compte avec le rôle spécifié")
    public ResponseEntity<ApiResponse<UserResponse>> createUser(
            @RequestBody @Valid CreateUserRequest request) {

        User user = userCommandUseCase.createUser(new UserCommandUseCase.CreateCommand(
                request.email(),
                request.password(),
                request.firstName(),
                request.lastName(),
                request.roleName()
        ));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Utilisateur créé avec succès", userDtoMapper.toResponse(user)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @Operation(summary = "Modifier un utilisateur", description = "Met à jour prénom, nom, rôle et statut actif")
    public ResponseEntity<ApiResponse<UserResponse>> updateUser(
            @PathVariable Long id,
            @RequestBody @Valid UpdateUserRequest request) {

        User user = userCommandUseCase.updateUser(new UserCommandUseCase.UpdateCommand(
                id,
                request.firstName(),
                request.lastName(),
                request.roleName(),
                request.active()
        ));
        return ResponseEntity.ok(ApiResponse.success("Utilisateur mis à jour", userDtoMapper.toResponse(user)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @Operation(summary = "Désactiver un utilisateur", description = "Désactivation logique — les données sont conservées")
    public ResponseEntity<Void> deactivateUser(@PathVariable Long id) {
        userCommandUseCase.deactivateUser(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/unlock")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @Operation(summary = "Déverrouiller un compte", description = "Réinitialise le compteur d'échecs et lève le verrou")
    public ResponseEntity<ApiResponse<Void>> unlockUser(@PathVariable Long id) {
        userCommandUseCase.unlockUser(id);
        return ResponseEntity.ok(ApiResponse.success("Compte déverrouillé avec succès"));
    }

    @GetMapping("/{id}/login-history")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @Operation(summary = "Historique connexions", description = "Retourne les événements LOGIN et LOGIN_FAILED de l'utilisateur")
    public ResponseEntity<ApiResponse<PaginatedResponse<AuditLogResponse>>> getLoginHistory(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {

        var result = userQueryUseCase.getUserLoginHistory(
                id,
                new PageRequest(page, Math.min(size, PageRequest.MAX_SIZE), "createdAt", "DESC")
        );
        var content = result.content().stream()
                .map(auditDtoMapper::toResponse)
                .toList();
        return ResponseEntity.ok(ApiResponse.success(new PaginatedResponse<>(
                content, result.page(), result.size(),
                result.totalElements(), result.totalPages(),
                result.first(), result.last()
        )));
    }
}
