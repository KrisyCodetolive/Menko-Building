package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.exception.AccountLockedException;
import com.menko.building.domain.exception.InvalidCredentialsException;
import com.menko.building.domain.exception.TokenExpiredException;
import com.menko.building.domain.port.in.*;
import com.menko.building.presentation.advice.GlobalExceptionHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock LoginUseCase          loginUseCase;
    @Mock RefreshTokenUseCase   refreshTokenUseCase;
    @Mock LogoutUseCase         logoutUseCase;
    @Mock ForgotPasswordUseCase forgotPasswordUseCase;
    @Mock ResetPasswordUseCase  resetPasswordUseCase;

    @InjectMocks AuthController sut;

    private MockMvc mockMvc;

    private static final UsernamePasswordAuthenticationToken AUTH_42 =
            UsernamePasswordAuthenticationToken.authenticated("42", null, java.util.List.of());

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(sut)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @AfterEach
    void tearDown() {
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    // ===== POST /api/v1/auth/login =====

    @Test
    void login_validCredentials_returns200WithTokens() throws Exception {
        when(loginUseCase.login(any())).thenReturn(new LoginUseCase.Result(
                "access-jwt", "refresh-token-abc", 900L,
                new LoginUseCase.UserInfo(1L, "admin@menko.fr", "Jean", "Dupont", "ADMIN")
        ));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@menko.fr\",\"password\":\"password123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").value("access-jwt"))
                .andExpect(jsonPath("$.data.refreshToken").value("refresh-token-abc"))
                .andExpect(jsonPath("$.data.expiresInSeconds").value(900))
                .andExpect(jsonPath("$.data.user.email").value("admin@menko.fr"))
                .andExpect(jsonPath("$.data.user.role").value("ADMIN"));
    }

    @Test
    void login_blankEmail_returns400ValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"\",\"password\":\"password123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.error.details").isArray());
    }

    @Test
    void login_missingPassword_returns400ValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@menko.fr\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }

    @Test
    void login_invalidCredentials_returns401() throws Exception {
        when(loginUseCase.login(any())).thenThrow(new InvalidCredentialsException());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@menko.fr\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void login_accountLocked_returns423() throws Exception {
        when(loginUseCase.login(any()))
                .thenThrow(new AccountLockedException(Instant.now().plusSeconds(1800)));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@menko.fr\",\"password\":\"pass\"}"))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.error.code").value("ACCOUNT_LOCKED"));
    }

    // ===== POST /api/v1/auth/refresh =====

    @Test
    void refresh_validToken_returns200WithNewTokens() throws Exception {
        when(refreshTokenUseCase.refresh(any())).thenReturn(
                new RefreshTokenUseCase.Result("new-access-jwt", "new-refresh", 900L)
        );

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"old-refresh\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").value("new-access-jwt"))
                .andExpect(jsonPath("$.data.refreshToken").value("new-refresh"));
    }

    @Test
    void refresh_expiredToken_returns401() throws Exception {
        when(refreshTokenUseCase.refresh(any())).thenThrow(new TokenExpiredException());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"expired-refresh\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("TOKEN_EXPIRED"));
    }

    // ===== POST /api/v1/auth/logout =====

    @Test
    void logout_authenticatedUser_returns200() throws Exception {
        doNothing().when(logoutUseCase).logout(any(), any(), any(), any());

        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"some-refresh-token\"}")
                        .principal(AUTH_42))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Déconnexion réussie"));
    }

    // ===== POST /api/v1/auth/forgot-password =====

    @Test
    void forgotPassword_anyEmail_returns200WithoutRevealingExistence() throws Exception {
        doNothing().when(forgotPasswordUseCase).requestPasswordReset(any());

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"unknown@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // ===== POST /api/v1/auth/reset-password =====

    @Test
    void resetPassword_validToken_returns200() throws Exception {
        doNothing().when(resetPasswordUseCase).resetPassword(any());

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"reset-tkn\",\"newPassword\":\"Menko2025!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void resetPassword_shortPassword_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"tkn\",\"newPassword\":\"abc\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
    }
}
