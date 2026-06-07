package com.menko.building.application.usecase;

import com.menko.building.domain.exception.DocumentNotFoundException;
import com.menko.building.domain.model.Document;
import com.menko.building.domain.port.out.DocumentRepositoryPort;
import com.menko.building.domain.valueobject.DocumentStatus;
import com.menko.building.domain.valueobject.DocumentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentQueryUseCaseImplTest {

    @Mock DocumentRepositoryPort documentRepository;

    @InjectMocks DocumentQueryUseCaseImpl sut;

    private Document buildDocument() {
        return Document.builder()
                .id(1L).projectId(1L).originalName("plan.pdf")
                .storedName("uuid.pdf").documentType(DocumentType.PLAN_MISSION)
                .mimeType("application/pdf").fileSize(1024L).version(1)
                .status(DocumentStatus.ACTIF).uploadedByUserId(1L)
                .storagePath("/uploads/1/uuid.pdf").createdAt(Instant.now()).build();
    }

    @Test
    void listByProject_delegatesToRepository() {
        when(documentRepository.findByProjectId(1L)).thenReturn(List.of(buildDocument()));

        List<Document> result = sut.listByProject(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getDocumentType()).isEqualTo(DocumentType.PLAN_MISSION);
    }

    @Test
    void listByProject_noDocuments_returnsEmptyList() {
        when(documentRepository.findByProjectId(1L)).thenReturn(List.of());

        List<Document> result = sut.listByProject(1L);

        assertThat(result).isEmpty();
    }

    @Test
    void getById_existing_returnsDocument() {
        when(documentRepository.findById(1L)).thenReturn(Optional.of(buildDocument()));

        Document result = sut.getById(1L);

        assertThat(result.getOriginalName()).isEqualTo("plan.pdf");
    }

    @Test
    void getById_notFound_throwsException() {
        when(documentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.getById(99L))
                .isInstanceOf(DocumentNotFoundException.class);
    }
}
