package com.menko.building.application.usecase;

import com.menko.building.domain.exception.AccountDisabledException;
import com.menko.building.domain.exception.InvalidTokenException;
import com.menko.building.domain.exception.TokenExpiredException;
import com.menko.building.domain.model.RefreshToken;
import com.menko.building.domain.model.Role;
import com.menko.building.domain.model.User;
import com.menko.building.domain.port.in.RefreshTokenUseCase.Command;
import com.menko.building.domain.port.in.RefreshTokenUseCase.Result;
import com.menko.building.domain.port.out.RefreshTokenRepositoryPort;
import com.menko.building.domain.port.out.TokenGeneratorPort;
import com.menko.building.domain.port.out.UserRepositoryPort;
import com.menko.building.domain.valueobject.Email;
import com.menko.building.domain.valueobject.UserId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenUseCaseImplTest {

    @Mock UserRepositoryPort         userRepository;
    @Mock RefreshTokenRepositoryPort refreshTokenRepository;
    @Mock TokenGeneratorPort         tokenGenerator;

    @InjectMocks RefreshTokenUseCaseImpl sut;

    private static final String RAW_TOKEN = "raw-refresh-token-string";
    private static final String IP        = "127.0.0.1";
    private static final String UA        = "JUnit/5";
    private static final Long   USER_ID   = 1L;

    private User activeUser;
    private RefreshToken validToken;

    @BeforeEach
    void setUp() {
        Role role = Role.builder().id(1L).name("ADMIN").permissions(Collections.emptySet()).build();
        activeUser = User.builder()
                .id(USER_ID).email(new Email("user@menko.com")).passwordHash("hash")
                .firstName("Test").lastName("User").role(role)
                .active(true).failedLoginCount(0).createdAt(Instant.now()).build();

        validToken = RefreshToken.builder()
                .id(1L).userId(new UserId(USER_ID))
                .tokenHash("placeholder") // will be overridden by SHA-256 in real call
                .expiresAt(Instant.now().plusSeconds(86400))
                .revoked(false).createdAt(Instant.now()).build();
    }

    @Test
    void refresh_validToken_returnsNewTokens() {
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(validToken));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(activeUser));
        when(tokenGenerator.generateRefreshToken()).thenReturn("new-refresh-token");
        when(tokenGenerator.generateAccessToken(any())).thenReturn("new-access-token");
        when(refreshTokenRepository.save(any())).thenReturn(validToken);

        Result result = sut.refresh(new Command(RAW_TOKEN, IP, UA));

        assertThat(result.accessToken()).isEqualTo("new-access-token");
        assertThat(result.refreshToken()).isEqualTo("new-refresh-token");
        assertThat(result.expiresInSeconds()).isEqualTo(900L);
        verify(refreshTokenRepository).revokeByTokenHash(anyString());
        verify(refreshTokenRepository).save(any());
    }

    @Test
    void refresh_tokenNotFound_throwsInvalidToken() {
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.refresh(new Command(RAW_TOKEN, IP, UA)))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void refresh_expiredToken_throwsTokenExpired() {
        RefreshToken expired = validToken.toBuilder()
                .expiresAt(Instant.now().minusSeconds(60)).build();
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> sut.refresh(new Command(RAW_TOKEN, IP, UA)))
                .isInstanceOf(TokenExpiredException.class);
    }

    @Test
    void refresh_revokedToken_throwsInvalidToken() {
        RefreshToken revoked = validToken.toBuilder().revoked(true).build();
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(revoked));

        assertThatThrownBy(() -> sut.refresh(new Command(RAW_TOKEN, IP, UA)))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void refresh_disabledUser_throwsAccountDisabled() {
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(validToken));
        User disabled = activeUser.toBuilder().active(false).build();
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(disabled));

        assertThatThrownBy(() -> sut.refresh(new Command(RAW_TOKEN, IP, UA)))
                .isInstanceOf(AccountDisabledException.class);
    }
}
