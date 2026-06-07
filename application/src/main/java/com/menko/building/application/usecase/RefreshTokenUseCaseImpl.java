package com.menko.building.application.usecase;

import com.menko.building.application.service.TokenHashUtil;
import com.menko.building.domain.exception.*;
import com.menko.building.domain.model.*;
import com.menko.building.domain.port.in.RefreshTokenUseCase;
import com.menko.building.domain.port.out.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional
public class RefreshTokenUseCaseImpl implements RefreshTokenUseCase {

    private static final long REFRESH_TOKEN_VALIDITY_DAYS = 7L;
    private static final long ACCESS_TOKEN_SECONDS        = 900L;

    private final UserRepositoryPort         userRepository;
    private final RefreshTokenRepositoryPort refreshTokenRepository;
    private final TokenGeneratorPort         tokenGenerator;

    @Override
    public Result refresh(Command command) {
        String tokenHash = TokenHashUtil.sha256(command.refreshToken());

        RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(InvalidTokenException::new);

        if (existing.isExpired()) {
            throw new TokenExpiredException("REFRESH_TOKEN");
        }
        if (existing.isRevoked()) {
            throw new InvalidTokenException("Token de rafraîchissement révoqué");
        }

        User user = userRepository.findById(existing.getUserId().value())
                .orElseThrow(() -> new UserNotFoundException(existing.getUserId().value()));

        if (!user.isActive()) {
            throw new AccountDisabledException();
        }

        // Rotation : révoque l'ancien, émet un nouveau
        refreshTokenRepository.revokeByTokenHash(tokenHash);

        String rawNewRefreshToken = tokenGenerator.generateRefreshToken();
        RefreshToken newToken = RefreshToken.builder()
                .userId(user.toUserId())
                .tokenHash(TokenHashUtil.sha256(rawNewRefreshToken))
                .expiresAt(Instant.now().plus(Duration.ofDays(REFRESH_TOKEN_VALIDITY_DAYS)))
                .revoked(false)
                .createdAt(Instant.now())
                .build();
        refreshTokenRepository.save(newToken);

        String newAccessToken = tokenGenerator.generateAccessToken(user);

        return new Result(newAccessToken, rawNewRefreshToken, ACCESS_TOKEN_SECONDS);
    }
}
