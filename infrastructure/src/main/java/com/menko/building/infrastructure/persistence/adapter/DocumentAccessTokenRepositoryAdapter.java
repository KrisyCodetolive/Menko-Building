package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.DocumentAccessToken;
import com.menko.building.domain.port.out.DocumentAccessTokenRepositoryPort;
import com.menko.building.infrastructure.persistence.entity.DocumentAccessTokenEntity;
import com.menko.building.infrastructure.persistence.repository.DocumentAccessTokenJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class DocumentAccessTokenRepositoryAdapter implements DocumentAccessTokenRepositoryPort {

    private final DocumentAccessTokenJpaRepository tokenJpaRepository;

    @Override
    @Transactional
    public DocumentAccessToken save(DocumentAccessToken token) {
        DocumentAccessTokenEntity entity = DocumentAccessTokenEntity.builder()
                .id(token.getId())
                .documentId(token.getDocumentId())
                .tokenHash(token.getTokenHash())
                .expiresAt(token.getExpiresAt())
                .used(token.isUsed())
                .createdAt(token.getCreatedAt() != null ? token.getCreatedAt() : Instant.now())
                .build();

        return toDomain(tokenJpaRepository.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DocumentAccessToken> findByTokenHash(String tokenHash) {
        return tokenJpaRepository.findByTokenHash(tokenHash).map(this::toDomain);
    }

    @Override
    @Transactional
    public void markAsUsed(Long tokenId) {
        tokenJpaRepository.markAsUsed(tokenId);
    }

    @Override
    @Transactional
    public void deleteExpiredTokens() {
        tokenJpaRepository.deleteExpiredTokens(Instant.now());
    }

    // ===== Mapping =====

    private DocumentAccessToken toDomain(DocumentAccessTokenEntity e) {
        return DocumentAccessToken.builder()
                .id(e.getId())
                .documentId(e.getDocumentId())
                .tokenHash(e.getTokenHash())
                .expiresAt(e.getExpiresAt())
                .used(e.isUsed())
                .createdAt(e.getCreatedAt())
                .build();
    }
}
