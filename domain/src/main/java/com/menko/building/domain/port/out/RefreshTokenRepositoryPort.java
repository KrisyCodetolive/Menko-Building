package com.menko.building.domain.port.out;

import com.menko.building.domain.model.RefreshToken;

import java.util.Optional;

public interface RefreshTokenRepositoryPort {

    RefreshToken save(RefreshToken token);

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    void revokeByTokenHash(String tokenHash);

    void revokeAllByUserId(Long userId);

    void deleteExpiredTokens();
}
