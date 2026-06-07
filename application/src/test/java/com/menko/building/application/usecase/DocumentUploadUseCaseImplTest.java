package com.menko.building.application.usecase;

import com.menko.building.domain.exception.DocumentNotFoundException;
import com.menko.building.domain.model.Document;
import com.menko.building.domain.port.in.DocumentUploadUseCase.UploadCommand;
import com.menko.building.domain.port.out.AuditLogRepositoryPort;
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
class DocumentUploadUseCaseImplTest {

    @Mock DocumentRepositoryPort documentRepository;
    @Mock DocumentStoragePort    documentStorage;
    @Mock AuditLogRepositoryPort auditLogRepository;

    @InjectMocks DocumentUploadUseCaseImpl sut;

    private Document savedDocument() {
        return Document.builder()
                .id(1L).projectId(1L).originalName("plan.pdf")
                .storedName("uuid.pdf").documentType(DocumentType.PLAN_MISSION)
                .mimeType("application/pdf").fileSize(1024L)
                .version(1).status(DocumentStatus.ACTIF)
                .uploadedByUserId(1L).storagePath("/uploads/1/uuid.pdf")
                .createdAt(Instant.now()).build();
    }

    @Test
    void uploadDocument_newDocument_setsVersionOne() {
        when(documentStorage.store(anyLong(), anyString(), any(), anyString()))
                .thenReturn("/uploads/1/uuid.pdf");
        when(documentRepository.save(any())).thenReturn(savedDocument());

        UploadCommand cmd = new UploadCommand(1L, "plan.pdf", "application/pdf",
                1024L, new ByteArrayInputStream(new byte[]{1, 2, 3}), "PLAN_MISSION", 1L, null);
        Document result = sut.uploadDocument(cmd);

        assertThat(result.getVersion()).isEqualTo(1);
        assertThat(result.getDocumentType()).isEqualTo(DocumentType.PLAN_MISSION);
        verify(auditLogRepository).save(any());
    }

    @Test
    void uploadDocument_withParent_incrementsVersion() {
        Document parent = savedDocument();
        when(documentRepository.findById(1L)).thenReturn(Optional.of(parent));
        when(documentStorage.store(anyLong(), anyString(), any(), anyString()))
                .thenReturn("/uploads/1/uuid-v2.pdf");
        Document v2 = savedDocument().toBuilder().version(2).build();
        when(documentRepository.save(any())).thenReturn(v2);

        UploadCommand cmd = new UploadCommand(1L, "plan-v2.pdf", "application/pdf",
                1024L, new ByteArrayInputStream(new byte[]{1, 2, 3}), "PLAN_MISSION", 1L, 1L);
        Document result = sut.uploadDocument(cmd);

        assertThat(result.getVersion()).isEqualTo(2);
    }

    @Test
    void uploadDocument_parentNotFound_throwsException() {
        when(documentRepository.findById(99L)).thenReturn(Optional.empty());

        UploadCommand cmd = new UploadCommand(1L, "plan.pdf", "application/pdf",
                1024L, new ByteArrayInputStream(new byte[]{}), "PLAN_MISSION", 1L, 99L);

        assertThatThrownBy(() -> sut.uploadDocument(cmd))
                .isInstanceOf(DocumentNotFoundException.class);
    }

    @Test
    void uploadDocument_noExtension_handledGracefully() {
        when(documentStorage.store(anyLong(), anyString(), any(), anyString()))
                .thenReturn("/uploads/1/uuid");
        when(documentRepository.save(any())).thenReturn(savedDocument());

        UploadCommand cmd = new UploadCommand(1L, "filenodot", "application/octet-stream",
                100L, new ByteArrayInputStream(new byte[]{}), "CARTE_SITE", 1L, null);

        assertThatCode(() -> sut.uploadDocument(cmd)).doesNotThrowAnyException();
    }

    @Test
    void deleteDocument_existing_deletesFromStorageAndDb() {
        Document doc = savedDocument();
        when(documentRepository.findById(1L)).thenReturn(Optional.of(doc));

        sut.deleteDocument(1L, 1L);

        verify(documentStorage).delete("/uploads/1/uuid.pdf");
        verify(documentRepository).deleteById(1L);
        verify(auditLogRepository).save(any());
    }

    @Test
    void deleteDocument_notFound_throwsException() {
        when(documentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> sut.deleteDocument(99L, 1L))
                .isInstanceOf(DocumentNotFoundException.class);
    }
}
