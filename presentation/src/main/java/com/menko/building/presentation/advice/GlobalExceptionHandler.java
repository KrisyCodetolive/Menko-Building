package com.menko.building.presentation.advice;

import com.menko.building.domain.exception.*;
import com.menko.building.presentation.rest.dto.response.ApiResponse;
import com.menko.building.presentation.rest.dto.response.ErrorDetail;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;
import java.util.ArrayList;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // ===== 401 — Credentials / Token =====

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidCredentials(
            InvalidCredentialsException ex, HttpServletRequest req) {
        return error(HttpStatus.UNAUTHORIZED, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(TokenExpiredException.class)
    public ResponseEntity<ApiResponse<Void>> handleTokenExpired(
            TokenExpiredException ex, HttpServletRequest req) {
        return error(HttpStatus.UNAUTHORIZED, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(InvalidTokenException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidToken(
            InvalidTokenException ex, HttpServletRequest req) {
        return error(HttpStatus.UNAUTHORIZED, ex.getErrorCode(), ex.getMessage(), req);
    }

    // ===== 403 — Access =====

    @ExceptionHandler(AccountDisabledException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccountDisabled(
            AccountDisabledException ex, HttpServletRequest req) {
        return error(HttpStatus.FORBIDDEN, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleDomainAccessDenied(
            AccessDeniedException ex, HttpServletRequest req) {
        return error(HttpStatus.FORBIDDEN, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleSpringAccessDenied(
            org.springframework.security.access.AccessDeniedException ex, HttpServletRequest req) {
        return error(HttpStatus.FORBIDDEN, "ACCESS_DENIED",
                "Vous n'avez pas les permissions requises pour cette ressource", req);
    }

    // ===== 404 — Not found =====

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleUserNotFound(
            UserNotFoundException ex, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(ProjectNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleProjectNotFound(
            ProjectNotFoundException ex, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(IntervenantNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleIntervenantNotFound(
            IntervenantNotFoundException ex, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(DocumentNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleDocumentNotFound(
            DocumentNotFoundException ex, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(DevisNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleDevisNotFound(
            DevisNotFoundException ex, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(FactureNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleFactureNotFound(
            FactureNotFoundException ex, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(DQENotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleDQENotFound(
            DQENotFoundException ex, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(PlanningPhaseNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handlePlanningNotFound(
            PlanningPhaseNotFoundException ex, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(MateriauNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleMateriauNotFound(
            MateriauNotFoundException ex, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(ControleNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleControleNotFound(
            ControleNotFoundException ex, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(FournisseurNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleFournisseurNotFound(
            FournisseurNotFoundException ex, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(BonLivraisonNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleBonLivraisonNotFound(
            BonLivraisonNotFoundException ex, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(LigneLivraisonNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleLigneLivraisonNotFound(
            LigneLivraisonNotFoundException ex, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(BonLivraisonWorkflowException.class)
    public ResponseEntity<ApiResponse<Void>> handleBonLivraisonWorkflow(
            BonLivraisonWorkflowException ex, HttpServletRequest req) {
        return error(HttpStatus.CONFLICT, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(WebhookNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleWebhookNotFound(
            WebhookNotFoundException ex, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, ex.getErrorCode(), ex.getMessage(), req);
    }

    // ===== 404 — Notification =====

    @ExceptionHandler(NotificationNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotificationNotFound(
            NotificationNotFoundException ex, HttpServletRequest req) {
        return error(HttpStatus.NOT_FOUND, ex.getErrorCode(), ex.getMessage(), req);
    }

    // ===== 401 — Token téléchargement invalide =====

    @ExceptionHandler(InvalidDownloadTokenException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidDownloadToken(
            InvalidDownloadTokenException ex, HttpServletRequest req) {
        return error(HttpStatus.UNAUTHORIZED, ex.getErrorCode(), ex.getMessage(), req);
    }

    // ===== 415 — Type de fichier non autorisé =====

    @ExceptionHandler(UnsupportedFileTypeException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnsupportedFileType(
            UnsupportedFileTypeException ex, HttpServletRequest req) {
        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ex.getErrorCode(), ex.getMessage(), req);
    }

    // ===== 500 — Erreur stockage =====

    @ExceptionHandler(StorageException.class)
    public ResponseEntity<ApiResponse<Void>> handleStorage(
            StorageException ex, HttpServletRequest req) {
        log.error("StorageException sur {} {}: {}", req.getMethod(), req.getRequestURI(), ex.getMessage(), ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, ex.getErrorCode(), ex.getMessage(), req);
    }

    // ===== 409 — Conflict =====

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ResponseEntity<ApiResponse<Void>> handleEmailAlreadyExists(
            EmailAlreadyExistsException ex, HttpServletRequest req) {
        return error(HttpStatus.CONFLICT, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(DevisWorkflowException.class)
    public ResponseEntity<ApiResponse<Void>> handleDevisWorkflow(
            DevisWorkflowException ex, HttpServletRequest req) {
        return error(HttpStatus.CONFLICT, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalState(
            IllegalStateException ex, HttpServletRequest req) {
        return error(HttpStatus.CONFLICT, "CONFLICT", ex.getMessage(), req);
    }

    // ===== 423 — Compte verrouillé =====

    @ExceptionHandler(AccountLockedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccountLocked(
            AccountLockedException ex, HttpServletRequest req) {
        List<String> details = new ArrayList<>();
        if (ex.getLockedUntil() != null) {
            details.add("lockedUntil: " + ex.getLockedUntil().toString());
        }
        return ResponseEntity.status(HttpStatus.LOCKED).body(ApiResponse.error(
                ErrorDetail.of(ex.getErrorCode(), ex.getMessage(), details, req.getRequestURI())
        ));
    }

    // ===== 400 — Validation & règles métier =====

    @ExceptionHandler(InvalidPasswordException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidPassword(
            InvalidPasswordException ex, HttpServletRequest req) {
        return error(HttpStatus.BAD_REQUEST, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(RoleNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleRoleNotFound(
            RoleNotFoundException ex, HttpServletRequest req) {
        return error(HttpStatus.BAD_REQUEST, ex.getErrorCode(), ex.getMessage(), req);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(
            MethodArgumentNotValidException ex, HttpServletRequest req) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .toList();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(
                ErrorDetail.of("VALIDATION_ERROR", "Données invalides", details, req.getRequestURI())
        ));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadableBody(
            HttpMessageNotReadableException ex, HttpServletRequest req) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST_BODY",
                "Corps de la requête invalide ou mal formé", req);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgument(
            IllegalArgumentException ex, HttpServletRequest req) {
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", ex.getMessage(), req);
    }

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ApiResponse<Void>> handleDomain(
            DomainException ex, HttpServletRequest req) {
        log.warn("DomainException non mappée : {} — {}", ex.getErrorCode(), ex.getMessage());
        return error(HttpStatus.BAD_REQUEST, ex.getErrorCode(), ex.getMessage(), req);
    }

    // ===== 500 — fallback =====

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(
            Exception ex, HttpServletRequest req) {
        log.error("Erreur inattendue sur {} {}", req.getMethod(), req.getRequestURI(), ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Une erreur interne s'est produite. Veuillez contacter le support.", req);
    }

    // ===== Helper =====

    private ResponseEntity<ApiResponse<Void>> error(
            HttpStatus status, String code, String message, HttpServletRequest req) {
        return ResponseEntity.status(status).body(
                ApiResponse.error(ErrorDetail.of(code, message, req.getRequestURI()))
        );
    }
}
