package com.menko.building.application.usecase;

import com.menko.building.domain.exception.*;
import com.menko.building.domain.model.AuditEntry;
import com.menko.building.domain.model.Role;
import com.menko.building.domain.model.User;
import com.menko.building.domain.port.in.LoginUseCase;
import com.menko.building.domain.port.out.*;
import com.menko.building.domain.valueobject.Email;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginUseCaseImplTest {

    @Mock UserRepositoryPort         userRepository;
    @Mock RefreshTokenRepositoryPort refreshTokenRepository;
    @Mock AuditLogRepositoryPort     auditLogRepository;
    @Mock PasswordHashPort           passwordHash;
    @Mock TokenGeneratorPort         tokenGenerator;

    @InjectMocks LoginUseCaseImpl sut;

    private static final String EMAIL    = "chef@menko.com";
    private static final String PASSWORD = "Test@1234";
    private static final String IP       = "127.0.0.1";
    private static final String UA       = "JUnit/5";

    private User activeUser;

    @BeforeEach
    void setUp() {
        Role role = Role.builder()
                .id(1L).name("ADMIN").permissions(Collections.emptySet()).build();

        activeUser = User.builder()
                .id(1L)
                .email(new Email(EMAIL))
                .passwordHash("$2b$hashed")
                .firstName("Chef").lastName("Chantier")
                .role(role)
                .active(true)
                .failedLoginCount(0)
                .createdAt(Instant.now())
                .build();
    }

    @Test
    void login_success_returnsTokensAndUserInfo() {
        when(userRepository.findByEmail(new Email(EMAIL))).thenReturn(Optional.of(activeUser));
        when(passwordHash.matches(PASSWORD, "$2b$hashed")).thenReturn(true);
        when(tokenGenerator.generateAccessToken(any())).thenReturn("access-token");
        when(tokenGenerator.generateRefreshToken()).thenReturn("refresh-token");

        LoginUseCase.Result result = sut.login(new LoginUseCase.Command(EMAIL, PASSWORD, IP, UA));

        assertThat(result.accessToken()).isEqualTo("access-token");
        assertThat(result.refreshToken()).isEqualTo("refresh-token");
        assertThat(result.expiresInSeconds()).isEqualTo(900L);
        assertThat(result.user().email()).isEqualTo(EMAIL);
        assertThat(result.user().role()).isEqualTo("ADMIN");

        verify(userRepository).save(argThat(u -> u.getLastLoginAt() != null && u.getFailedLoginCount() == 0));
        verify(refreshTokenRepository).save(any());

        ArgumentCaptor<AuditEntry> auditCaptor = ArgumentCaptor.forClass(AuditEntry.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        assertThat(auditCaptor.getValue().isSuccess()).isTrue();
    }

    @Test
    void login_userNotFound_throwsInvalidCredentials() {
        when(userRepository.findByEmail(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.login(new LoginUseCase.Command(EMAIL, PASSWORD, IP, UA)))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(auditLogRepository).save(argThat(e -> !e.isSuccess()));
        verify(userRepository, never()).save(any());
    }

    @Test
    void login_wrongPassword_incrementsFailedCount() {
        when(userRepository.findByEmail(any())).thenReturn(Optional.of(activeUser));
        when(passwordHash.matches(any(), any())).thenReturn(false);

        assertThatThrownBy(() -> sut.login(new LoginUseCase.Command(EMAIL, PASSWORD, IP, UA)))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(userRepository).save(argThat(u -> u.getFailedLoginCount() == 1));
    }

    @Test
    void login_fifthWrongAttempt_locksAccount() {
        User almostLocked = activeUser.toBuilder().failedLoginCount(4).build();
        when(userRepository.findByEmail(any())).thenReturn(Optional.of(almostLocked));
        when(passwordHash.matches(any(), any())).thenReturn(false);

        assertThatThrownBy(() -> sut.login(new LoginUseCase.Command(EMAIL, PASSWORD, IP, UA)))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(userRepository).save(argThat(u ->
                u.getFailedLoginCount() == 5 && u.getLockedUntil() != null
        ));
    }

    @Test
    void login_accountDisabled_throwsAccountDisabled() {
        User disabled = activeUser.toBuilder().active(false).build();
        when(userRepository.findByEmail(any())).thenReturn(Optional.of(disabled));

        assertThatThrownBy(() -> sut.login(new LoginUseCase.Command(EMAIL, PASSWORD, IP, UA)))
                .isInstanceOf(AccountDisabledException.class);

        verify(passwordHash, never()).matches(any(), any());
    }

    @Test
    void login_accountLocked_throwsAccountLocked() {
        User locked = activeUser.lockUntil(Instant.now().plusSeconds(3600));
        when(userRepository.findByEmail(any())).thenReturn(Optional.of(locked));

        assertThatThrownBy(() -> sut.login(new LoginUseCase.Command(EMAIL, PASSWORD, IP, UA)))
                .isInstanceOf(AccountLockedException.class);

        verify(passwordHash, never()).matches(any(), any());
    }

    @Test
    void login_withInvalidEmailFormat_throwsInvalidCredentials() {
        assertThatThrownBy(() -> sut.login(new LoginUseCase.Command("not-an-email", PASSWORD, IP, UA)))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}
