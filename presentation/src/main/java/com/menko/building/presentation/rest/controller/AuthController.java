package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.port.in.*;
import com.menko.building.domain.valueobject.UserId;
import com.menko.building.presentation.rest.dto.request.*;
import com.menko.building.presentation.rest.dto.response.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Authentification", description = "Login, logout, refresh token, réinitialisation mot de passe")
public class AuthController {

    private final LoginUseCase          loginUseCase;
    private final RefreshTokenUseCase   refreshTokenUseCase;
    private final LogoutUseCase         logoutUseCase;
    private final ForgotPasswordUseCase forgotPasswordUseCase;
    private final ResetPasswordUseCase  resetPasswordUseCase;

    @PostMapping("/login")
    @SecurityRequirements({})
    @Operation(
            summary     = "Connexion",
            description = "Authentifie l'utilisateur et retourne les tokens JWT (access 15min + refresh 7j)"
    )
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @RequestBody @Valid LoginRequest request,
            HttpServletRequest httpRequest) {

        LoginUseCase.Result result = loginUseCase.login(new LoginUseCase.Command(
                request.email(),
                request.password(),
                getClientIp(httpRequest),
                httpRequest.getHeader(HttpHeaders.USER_AGENT)
        ));

        LoginResponse response = new LoginResponse(
                result.accessToken(),
                result.refreshToken(),
                result.expiresInSeconds(),
                new LoginResponse.UserInfoDto(
                        result.user().id(),
                        result.user().email(),
                        result.user().firstName(),
                        result.user().lastName(),
                        result.user().role()
                )
        );
        return ResponseEntity.ok(ApiResponse.success("Connexion réussie", response));
    }

    @PostMapping("/refresh")
    @SecurityRequirements({})
    @Operation(
            summary     = "Renouvellement token",
            description = "Échange un refresh token contre un nouveau pair de tokens (rotation automatique)"
    )
    public ResponseEntity<ApiResponse<TokenRefreshResponse>> refresh(
            @RequestBody @Valid RefreshTokenRequest request,
            HttpServletRequest httpRequest) {

        RefreshTokenUseCase.Result result = refreshTokenUseCase.refresh(new RefreshTokenUseCase.Command(
                request.refreshToken(),
                getClientIp(httpRequest),
                httpRequest.getHeader(HttpHeaders.USER_AGENT)
        ));
        return ResponseEntity.ok(ApiResponse.success(new TokenRefreshResponse(
                result.accessToken(),
                result.refreshToken(),
                result.expiresInSeconds()
        )));
    }

    @PostMapping("/logout")
    @SecurityRequirement(name = "Bearer")
    @Operation(
            summary     = "Déconnexion",
            description = "Révoque le refresh token côté serveur. Requiert un access token valide."
    )
    public ResponseEntity<ApiResponse<Void>> logout(
            @RequestBody @Valid LogoutRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        Long userId = Long.valueOf(authentication.getName());
        logoutUseCase.logout(
                request.refreshToken(),
                new UserId(userId),
                getClientIp(httpRequest),
                httpRequest.getHeader(HttpHeaders.USER_AGENT)
        );
        return ResponseEntity.ok(ApiResponse.success("Déconnexion réussie"));
    }

    @PostMapping("/forgot-password")
    @SecurityRequirements({})
    @Operation(
            summary     = "Mot de passe oublié",
            description = "Envoie un email de réinitialisation. Ne révèle pas si l'email existe en base."
    )
    public ResponseEntity<ApiResponse<Void>> forgotPassword(
            @RequestBody @Valid ForgotPasswordRequest request) {

        forgotPasswordUseCase.requestPasswordReset(request.email());
        return ResponseEntity.ok(ApiResponse.success(
                "Si cet email est connu, un lien de réinitialisation a été envoyé"));
    }

    @PostMapping("/reset-password")
    @SecurityRequirements({})
    @Operation(
            summary     = "Réinitialisation mot de passe",
            description = "Réinitialise le mot de passe avec le token reçu par email (valide 1h)"
    )
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @RequestBody @Valid ResetPasswordRequest request) {

        resetPasswordUseCase.resetPassword(new ResetPasswordUseCase.Command(
                request.token(),
                request.newPassword()
        ));
        return ResponseEntity.ok(ApiResponse.success("Mot de passe réinitialisé avec succès"));
    }

    private String getClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
