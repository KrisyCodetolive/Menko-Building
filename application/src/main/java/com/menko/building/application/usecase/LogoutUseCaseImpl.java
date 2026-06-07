package com.menko.building.application.usecase;

import com.menko.building.application.service.TokenHashUtil;
import com.menko.building.domain.model.AuditEntry;
import com.menko.building.domain.port.in.LogoutUseCase;
import com.menko.building.domain.port.out.AuditLogRepositoryPort;
import com.menko.building.domain.port.out.RefreshTokenRepositoryPort;
import com.menko.building.domain.valueobject.UserId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class LogoutUseCaseImpl implements LogoutUseCase {

    private final RefreshTokenRepositoryPort refreshTokenRepository;
    private final AuditLogRepositoryPort     auditLogRepository;

    @Override
    public void logout(String refreshToken, UserId userId, String ipAddress, String userAgent) {
        String tokenHash = TokenHashUtil.sha256(refreshToken);
        refreshTokenRepository.revokeByTokenHash(tokenHash);
        auditLogRepository.save(AuditEntry.logout(userId, ipAddress, userAgent));
    }
}
