package com.menko.building.presentation.advice;

import com.menko.building.domain.exception.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(new StubController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    // ===== 404 =====

    @Test
    void projectNotFoundException_returns404WithCode() throws Exception {
        mockMvc.perform(get("/ex/project-not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("PROJECT_NOT_FOUND"));
    }

    // ===== 401 =====

    @Test
    void invalidCredentialsException_returns401WithCode() throws Exception {
        mockMvc.perform(get("/ex/invalid-credentials"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("INVALID_CREDENTIALS"));
    }

    // ===== 423 =====

    @Test
    void accountLockedException_returns423WithLockedUntilInDetails() throws Exception {
        mockMvc.perform(get("/ex/account-locked"))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_LOCKED"))
                .andExpect(jsonPath("$.error.details[0]").value(Matchers.containsString("lockedUntil")));
    }

    // ===== 409 =====

    @Test
    void emailAlreadyExistsException_returns409WithCode() throws Exception {
        mockMvc.perform(get("/ex/email-exists"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("EMAIL_ALREADY_EXISTS"));
    }

    @Test
    void devisWorkflowException_returns409WithCode() throws Exception {
        mockMvc.perform(get("/ex/devis-workflow"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("DEVIS_WORKFLOW_INVALID"));
    }

    // ===== 415 =====

    @Test
    void unsupportedFileTypeException_returns415WithCode() throws Exception {
        mockMvc.perform(get("/ex/unsupported-type"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.error.code").value("UNSUPPORTED_FILE_TYPE"));
    }

    // ===== 500 =====

    @Test
    void storageException_returns500WithCode() throws Exception {
        mockMvc.perform(get("/ex/storage-error"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.code").value("STORAGE_ERROR"));
    }

    @Test
    void unexpectedException_returns500WithInternalError() throws Exception {
        mockMvc.perform(get("/ex/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.code").value("INTERNAL_ERROR"));
    }

    // ===== 400 =====

    @Test
    void illegalArgumentException_returns400WithValidationError() throws Exception {
        mockMvc.perform(get("/ex/illegal-argument"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void methodArgumentNotValidException_returns400WithFieldDetails() throws Exception {
        mockMvc.perform(post("/ex/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.error.details").isArray());
    }

    @Test
    void malformedJson_returns400WithInvalidBodyCode() throws Exception {
        mockMvc.perform(post("/ex/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{malformed json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_REQUEST_BODY"));
    }

    // ===== 403 =====

    @Test
    void springAccessDeniedException_returns403WithCode() throws Exception {
        mockMvc.perform(get("/ex/spring-access-denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("ACCESS_DENIED"));
    }

    // ===== Response shape =====

    @Test
    void errorResponse_hasSuccessFalseAndTimestampAndPath() throws Exception {
        mockMvc.perform(get("/ex/project-not-found"))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.error.path").isNotEmpty());
    }

    // ===== Stub controller =====

    @RestController
    static class StubController {

        @GetMapping("/ex/project-not-found")
        void projectNotFound() { throw new ProjectNotFoundException(42L); }

        @GetMapping("/ex/invalid-credentials")
        void invalidCreds() { throw new InvalidCredentialsException(); }

        @GetMapping("/ex/account-locked")
        void accountLocked() { throw new AccountLockedException(Instant.now().plusSeconds(1800)); }

        @GetMapping("/ex/email-exists")
        void emailExists() { throw new EmailAlreadyExistsException("test@menko.fr"); }

        @GetMapping("/ex/devis-workflow")
        void devisWorkflow() { throw new DevisWorkflowException("BROUILLON", "VALIDE"); }

        @GetMapping("/ex/unsupported-type")
        void unsupportedType() { throw new UnsupportedFileTypeException("application/x-msdownload"); }

        @GetMapping("/ex/storage-error")
        void storageError() { throw new StorageException("Disque plein"); }

        @GetMapping("/ex/unexpected")
        void unexpected() { throw new RuntimeException("Erreur inattendue"); }

        @GetMapping("/ex/illegal-argument")
        void illegalArgument() { throw new IllegalArgumentException("Valeur invalide"); }

        @GetMapping("/ex/spring-access-denied")
        void springAccessDenied() {
            throw new org.springframework.security.access.AccessDeniedException("Forbidden");
        }

        @PostMapping("/ex/validate")
        void validate(@RequestBody @Valid StubDto dto) {}

        record StubDto(@NotBlank String name) {}
    }
}
