package com.menko.building.application.usecase;

import com.menko.building.application.service.TokenHashUtil;
import com.menko.building.domain.exception.DocumentNotFoundException;
import com.menko.building.domain.exception.InvalidDownloadTokenException;
import com.menko.building.domain.model.Document;
import com.menko.building.domain.model.DocumentAccessToken;
import com.menko.building.domain.port.in.DocumentDownloadUseCase;
import com.menko.building.domain.port.out.DocumentAccessTokenRepositoryPort;
import com.menko.building.domain.port.out.DocumentRepositoryPort;
import com.menko.building.domain.port.out.DocumentStoragePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
@Transactional
public class DocumentDownloadUseCaseImpl implements DocumentDownloadUseCase {

    private static final int  TOKEN_TTL_MINUTES  = 30;
    private static final int  TOKEN_BYTES         = 32;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final DocumentRepositoryPort            documentRepository;
    private final DocumentAccessTokenRepositoryPort tokenRepository;
    private final DocumentStoragePort               documentStorage;

    @Override
    public DownloadTokenResult generateDownloadToken(Long documentId, Long requestingUserId) {
        // Verify document exists before issuing a token
        documentRepository.findById(documentId)
                .orElseThrow(() -> new DocumentNotFoundException(documentId));

        String rawToken  = generateSecureToken();
        String tokenHash = TokenHashUtil.sha256(rawToken);
        Instant expiresAt = Instant.now().plusSeconds(TOKEN_TTL_MINUTES * 60L);

        tokenRepository.save(DocumentAccessToken.builder()
                .documentId(documentId)
                .tokenHash(tokenHash)
                .expiresAt(expiresAt)
                .used(false)
                .createdAt(Instant.now())
                .build());

        return new DownloadTokenResult(rawToken, expiresAt);
    }

    @Override
    public DownloadResult download(String token) {
        String tokenHash = TokenHashUtil.sha256(token);

        DocumentAccessToken accessToken = tokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(InvalidDownloadTokenException::new);

        if (accessToken.isUsed() || Instant.now().isAfter(accessToken.getExpiresAt())) {
            throw new InvalidDownloadTokenException();
        }

        tokenRepository.markAsUsed(accessToken.getId());

        Document document = documentRepository.findById(accessToken.getDocumentId())
                .orElseThrow(() -> new DocumentNotFoundException(accessToken.getDocumentId()));

        return new DownloadResult(document, documentStorage.retrieve(document.getStoragePath()));
    }

    private String generateSecureToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        SECURE_RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}
