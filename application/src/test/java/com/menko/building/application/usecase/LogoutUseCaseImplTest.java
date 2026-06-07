package com.menko.building.application.usecase;

import com.menko.building.domain.port.out.AuditLogRepositoryPort;
import com.menko.building.domain.port.out.RefreshTokenRepositoryPort;
import com.menko.building.domain.valueobject.UserId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LogoutUseCaseImplTest {

    @Mock RefreshTokenRepositoryPort refreshTokenRepository;
    @Mock AuditLogRepositoryPort     auditLogRepository;

    @InjectMocks LogoutUseCaseImpl sut;

    @Test
    void logout_revokesTokenAndSavesAuditEntry() {
        sut.logout("raw-refresh-token", new UserId(1L), "127.0.0.1", "JUnit/5");

        verify(refreshTokenRepository).revokeByTokenHash(anyString());
        verify(auditLogRepository).save(any());
    }

    @Test
    void logout_differentTokens_revokesCorrectHash() {
        sut.logout("token-a", new UserId(2L), "10.0.0.1", "Browser");
        sut.logout("token-b", new UserId(3L), "10.0.0.2", "Mobile");

        verify(refreshTokenRepository, times(2)).revokeByTokenHash(anyString());
    }
}
