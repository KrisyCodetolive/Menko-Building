package com.menko.building.application.usecase;

import com.menko.building.domain.exception.InvalidPasswordException;
import com.menko.building.domain.exception.InvalidTokenException;
import com.menko.building.domain.model.Role;
import com.menko.building.domain.model.User;
import com.menko.building.domain.port.in.ResetPasswordUseCase.Command;
import com.menko.building.domain.port.out.AuditLogRepositoryPort;
import com.menko.building.domain.port.out.PasswordHashPort;
import com.menko.building.domain.port.out.RefreshTokenRepositoryPort;
import com.menko.building.domain.port.out.UserRepositoryPort;
import com.menko.building.domain.valueobject.Email;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResetPasswordUseCaseImplTest {

    @Mock UserRepositoryPort         userRepository;
    @Mock PasswordHashPort           passwordHash;
    @Mock RefreshTokenRepositoryPort refreshTokenRepository;
    @Mock AuditLogRepositoryPort     auditLogRepository;

    @InjectMocks ResetPasswordUseCaseImpl sut;

    private User userWithValidToken;

    @BeforeEach
    void setUp() {
        Role role = Role.builder().id(1L).name("ADMIN").permissions(Collections.emptySet()).build();
        userWithValidToken = User.builder()
                .id(1L).email(new Email("user@menko.com")).passwordHash("oldhash")
                .firstName("Test").lastName("User").role(role).active(true)
                .failedLoginCount(0).createdAt(Instant.now())
                .passwordResetToken("valid-token")
                .passwordResetTokenExpiry(Instant.now().plusSeconds(3600))
                .build();
    }

    @Test
    void resetPassword_validTokenAndStrongPassword_resetsSuccessfully() {
        when(userRepository.findByPasswordResetToken("valid-token"))
                .thenReturn(Optional.of(userWithValidToken));
        when(passwordHash.encode("NewPass1")).thenReturn("newhash");
        when(userRepository.save(any())).thenReturn(userWithValidToken);

        sut.resetPassword(new Command("valid-token", "NewPass1"));

        verify(userRepository).save(argThat(u ->
                u.getPasswordHash().equals("newhash") &&
                u.getPasswordResetToken() == null));
        verify(refreshTokenRepository).revokeAllByUserId(1L);
        verify(auditLogRepository).save(any());
    }

    @Test
    void resetPassword_tokenNotFound_throwsInvalidToken() {
        when(userRepository.findByPasswordResetToken("invalid")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.resetPassword(new Command("invalid", "NewPass1")))
                .isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void resetPassword_weakPasswordNoUppercase_throwsInvalidPassword() {
        assertThatThrownBy(() -> sut.resetPassword(new Command("token", "nouppercas1")))
                .isInstanceOf(InvalidPasswordException.class)
                .hasMessageContaining("majuscule");
    }

    @Test
    void resetPassword_weakPasswordNoDigit_throwsInvalidPassword() {
        assertThatThrownBy(() -> sut.resetPassword(new Command("token", "NoDigitPass")))
                .isInstanceOf(InvalidPasswordException.class)
                .hasMessageContaining("chiffre");
    }

    @Test
    void resetPassword_passwordTooShort_throwsInvalidPassword() {
        assertThatThrownBy(() -> sut.resetPassword(new Command("token", "S1x")))
                .isInstanceOf(InvalidPasswordException.class)
                .hasMessageContaining("8 caractères");
    }

    @Test
    void resetPassword_expiredToken_throwsInvalidToken() {
        User expiredUser = userWithValidToken.toBuilder()
                .passwordResetTokenExpiry(Instant.now().minusSeconds(60)).build();
        when(userRepository.findByPasswordResetToken("expired"))
                .thenReturn(Optional.of(expiredUser));

        assertThatThrownBy(() -> sut.resetPassword(new Command("expired", "NewPass1")))
                .isInstanceOf(InvalidTokenException.class);
    }
}
