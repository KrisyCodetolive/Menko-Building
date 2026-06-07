package com.menko.building.application.usecase;

import com.menko.building.domain.model.Role;
import com.menko.building.domain.model.User;
import com.menko.building.domain.port.out.NotificationPort;
import com.menko.building.domain.port.out.TokenGeneratorPort;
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

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ForgotPasswordUseCaseImplTest {

    @Mock UserRepositoryPort userRepository;
    @Mock TokenGeneratorPort tokenGenerator;
    @Mock NotificationPort   notification;

    @InjectMocks ForgotPasswordUseCaseImpl sut;

    private User activeUser;

    @BeforeEach
    void setUp() {
        Role role = Role.builder().id(1L).name("ADMIN").permissions(Collections.emptySet()).build();
        activeUser = User.builder()
                .id(1L).email(new Email("user@menko.com")).passwordHash("hash")
                .firstName("Test").lastName("User").role(role)
                .active(true).failedLoginCount(0).createdAt(Instant.now()).build();
    }

    @Test
    void requestPasswordReset_activeUser_sendsEmailWithToken() {
        when(userRepository.findByEmail(new Email("user@menko.com")))
                .thenReturn(Optional.of(activeUser));
        when(tokenGenerator.generatePasswordResetToken()).thenReturn("reset-token-xyz");
        when(userRepository.save(any())).thenReturn(activeUser);

        sut.requestPasswordReset("user@menko.com");

        verify(userRepository).save(argThat(u -> "reset-token-xyz".equals(u.getPasswordResetToken())));
        verify(notification).sendPasswordResetEmail(eq("user@menko.com"), eq("reset-token-xyz"), any());
    }

    @Test
    void requestPasswordReset_userNotFound_doesNothing() {
        when(userRepository.findByEmail(any())).thenReturn(Optional.empty());

        sut.requestPasswordReset("unknown@menko.com");

        verify(userRepository, never()).save(any());
        verify(notification, never()).sendPasswordResetEmail(any(), any(), any());
    }

    @Test
    void requestPasswordReset_disabledUser_doesNotSendEmail() {
        User disabled = activeUser.toBuilder().active(false).build();
        when(userRepository.findByEmail(new Email("user@menko.com")))
                .thenReturn(Optional.of(disabled));

        sut.requestPasswordReset("user@menko.com");

        verify(notification, never()).sendPasswordResetEmail(any(), any(), any());
    }

    @Test
    void requestPasswordReset_invalidEmailFormat_doesNothing() {
        sut.requestPasswordReset("not-an-email");

        verifyNoInteractions(userRepository);
        verifyNoInteractions(notification);
    }
}
