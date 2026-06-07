package com.menko.building.application.usecase;

import com.menko.building.domain.exception.DocumentNotFoundException;
import com.menko.building.domain.exception.InvalidDownloadTokenException;
import com.menko.building.domain.model.Document;
import com.menko.building.domain.model.DocumentAccessToken;
import com.menko.building.domain.port.in.DocumentDownloadUseCase.DownloadResult;
import com.menko.building.domain.port.in.DocumentDownloadUseCase.DownloadTokenResult;
import com.menko.building.domain.port.out.DocumentAccessTokenRepositoryPort;
import com.menko.building.domain.port.out.DocumentRepositoryPort;
import com.menko.building.domain.port.out.DocumentStoragePort;
import com.menko.building.domain.valueobject.DocumentStatus;
import com.menko.building.domain.valueobject.DocumentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentDownloadUseCaseImplTest {

    @Mock DocumentRepositoryPort            documentRepository;
    @Mock DocumentAccessTokenRepositoryPort tokenRepository;
    @Mock DocumentStoragePort               documentStorage;

    @InjectMocks DocumentDownloadUseCaseImpl sut;

    private Document sampleDocument() {
        return Document.builder()
                .id(1L).projectId(1L).originalName("plan.pdf")
                .storedName("uuid.pdf").documentType(DocumentType.PLAN_MISSION)
                .mimeType("application/pdf").fileSize(1024L).version(1)
                .status(DocumentStatus.ACTIF).uploadedByUserId(1L)
                .storagePath("/uploads/1/uuid.pdf").createdAt(Instant.now()).build();
    }

    @Test
    void generateDownloadToken_existingDocument_returnsToken() {
        when(documentRepository.findById(1L)).thenReturn(Optional.of(sampleDocument()));
        when(tokenRepository.save(any())).thenReturn(DocumentAccessToken.builder()
                .id(1L).documentId(1L).tokenHash("hash")
                .expiresAt(Instant.now().plusSeconds(1800))
                .used(false).createdAt(Instant.now()).build());

        DownloadTokenResult result = sut.generateDownloadToken(1L, 1L);

        assertThat(result.token()).isNotBlank();
        assertThat(result.expiresAt()).isAfter(Instant.now());
    }

    @Test
    void generateDownloadToken_documentNotFound_throwsException() {
        when(documentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.generateDownloadToken(99L, 1L))
                .isInstanceOf(DocumentNotFoundException.class);
    }

    @Test
    void download_validToken_returnsDocumentContent() {
        Document doc = sampleDocument();
        DocumentAccessToken accessToken = DocumentAccessToken.builder()
                .id(1L).documentId(1L).tokenHash("hash")
                .expiresAt(Instant.now().plusSeconds(1800))
                .used(false).createdAt(Instant.now()).build();

        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(accessToken));
        when(documentRepository.findById(1L)).thenReturn(Optional.of(doc));
        InputStream stream = new ByteArrayInputStream(new byte[]{1, 2, 3});
        when(documentStorage.retrieve("/uploads/1/uuid.pdf")).thenReturn(stream);

        // Use a valid-looking 64-char hex token
        DownloadResult result = sut.download("a".repeat(64));

        assertThat(result.document().getOriginalName()).isEqualTo("plan.pdf");
        assertThat(result.content()).isNotNull();
        verify(tokenRepository).markAsUsed(1L);
    }

    @Test
    void download_tokenNotFound_throwsException() {
        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.download("unknowntoken"))
                .isInstanceOf(InvalidDownloadTokenException.class);
    }

    @Test
    void download_alreadyUsedToken_throwsException() {
        DocumentAccessToken usedToken = DocumentAccessToken.builder()
                .id(1L).documentId(1L).tokenHash("hash")
                .expiresAt(Instant.now().plusSeconds(1800))
                .used(true).createdAt(Instant.now()).build();

        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(usedToken));

        assertThatThrownBy(() -> sut.download("sometoken"))
                .isInstanceOf(InvalidDownloadTokenException.class);
    }

    @Test
    void download_expiredToken_throwsException() {
        DocumentAccessToken expiredToken = DocumentAccessToken.builder()
                .id(1L).documentId(1L).tokenHash("hash")
                .expiresAt(Instant.now().minusSeconds(60))
                .used(false).createdAt(Instant.now()).build();

        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(expiredToken));

        assertThatThrownBy(() -> sut.download("sometoken"))
                .isInstanceOf(InvalidDownloadTokenException.class);
    }
}
