package com.menko.building.domain.port.out;

import com.menko.building.domain.model.DocumentAccessToken;

import java.util.Optional;

public interface DocumentAccessTokenRepositoryPort {

    DocumentAccessToken save(DocumentAccessToken token);

    Optional<DocumentAccessToken> findByTokenHash(String tokenHash);

    void markAsUsed(Long tokenId);

    void deleteExpiredTokens();
}
