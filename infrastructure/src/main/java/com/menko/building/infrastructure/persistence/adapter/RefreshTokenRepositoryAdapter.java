package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.RefreshToken;
import com.menko.building.domain.port.out.RefreshTokenRepositoryPort;
import com.menko.building.domain.valueobject.UserId;
import com.menko.building.infrastructure.persistence.entity.RefreshTokenEntity;
import com.menko.building.infrastructure.persistence.repository.RefreshTokenJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class RefreshTokenRepositoryAdapter implements RefreshTokenRepositoryPort {

    private final RefreshTokenJpaRepository refreshTokenJpaRepository;

    @Override
    public RefreshToken save(RefreshToken token) {
        return toDomain(refreshTokenJpaRepository.save(toEntity(token)));
    }

    @Override
    public Optional<RefreshToken> findByTokenHash(String tokenHash) {
        return refreshTokenJpaRepository.findByTokenHash(tokenHash).map(this::toDomain);
    }

    @Override
    public void revokeByTokenHash(String tokenHash) {
        refreshTokenJpaRepository.revokeByTokenHash(tokenHash, Instant.now());
    }

    @Override
    public void revokeAllByUserId(Long userId) {
        refreshTokenJpaRepository.revokeAllByUserId(userId, Instant.now());
    }

    @Override
    public void deleteExpiredTokens() {
        refreshTokenJpaRepository.deleteExpiredTokens(Instant.now());
    }

    private RefreshToken toDomain(RefreshTokenEntity e) {
        return RefreshToken.builder()
                .id(e.getId())
                .tokenHash(e.getTokenHash())
                .userId(new UserId(e.getUserId()))
                .expiresAt(e.getExpiresAt())
                .revoked(e.isRevoked())
                .revokedAt(e.getRevokedAt())
                .ipAddress(e.getIpAddress())
                .userAgent(e.getUserAgent())
                .createdAt(e.getCreatedAt())
                .build();
    }

    private RefreshTokenEntity toEntity(RefreshToken r) {
        return RefreshTokenEntity.builder()
                .id(r.getId())
                .tokenHash(r.getTokenHash())
                .userId(r.getUserId().value())
                .expiresAt(r.getExpiresAt())
                .revoked(r.isRevoked())
                .revokedAt(r.getRevokedAt())
                .ipAddress(r.getIpAddress())
                .userAgent(r.getUserAgent())
                .createdAt(r.getCreatedAt() != null ? r.getCreatedAt() : Instant.now())
                .build();
    }
}
