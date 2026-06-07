package com.menko.building.application.usecase;

import com.menko.building.domain.exception.DocumentNotFoundException;
import com.menko.building.domain.model.AuditEntry;
import com.menko.building.domain.model.Document;
import com.menko.building.domain.port.in.DocumentUploadUseCase;
import com.menko.building.domain.port.out.AuditLogRepositoryPort;
import com.menko.building.domain.port.out.DocumentRepositoryPort;
import com.menko.building.domain.port.out.DocumentStoragePort;
import com.menko.building.domain.valueobject.DocumentStatus;
import com.menko.building.domain.valueobject.DocumentType;
import com.menko.building.domain.valueobject.UserId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class DocumentUploadUseCaseImpl implements DocumentUploadUseCase {

    private final DocumentRepositoryPort documentRepository;
    private final DocumentStoragePort    documentStorage;
    private final AuditLogRepositoryPort auditLogRepository;

    @Override
    public Document uploadDocument(UploadCommand command) {
        DocumentType docType = DocumentType.fromString(command.documentType());

        int version = 1;
        if (command.parentDocumentId() != null) {
            Document parent = documentRepository.findById(command.parentDocumentId())
                    .orElseThrow(() -> new DocumentNotFoundException(command.parentDocumentId()));
            version = parent.getVersion() + 1;
        }

        String storedName = UUID.randomUUID() + extractExtension(command.originalName());

        String storagePath = documentStorage.store(
                command.projectId(),
                storedName,
                command.content(),
                command.contentType()
        );

        Document document = Document.builder()
                .projectId(command.projectId())
                .originalName(command.originalName())
                .storedName(storedName)
                .documentType(docType)
                .mimeType(command.contentType())
                .fileSize(command.fileSize())
                .version(version)
                .parentDocumentId(command.parentDocumentId())
                .status(DocumentStatus.ACTIF)
                .uploadedByUserId(command.uploadedByUserId())
                .storagePath(storagePath)
                .createdAt(Instant.now())
                .build();

        Document saved = documentRepository.save(document);

        auditLogRepository.save(AuditEntry.builder()
                .userId(new UserId(command.uploadedByUserId()))
                .action("DOCUMENT_UPLOADED")
                .entityType("Document")
                .entityId(String.valueOf(saved.getId()))
                .newValue("{\"originalName\":\"" + command.originalName() + "\",\"version\":" + version + "}")
                .success(true)
                .createdAt(Instant.now())
                .build());

        return saved;
    }

    @Override
    public void deleteDocument(Long documentId, Long requestingUserId) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new DocumentNotFoundException(documentId));

        documentStorage.delete(document.getStoragePath());
        documentRepository.deleteById(documentId);

        auditLogRepository.save(AuditEntry.builder()
                .userId(new UserId(requestingUserId))
                .action("DOCUMENT_DELETED")
                .entityType("Document")
                .entityId(String.valueOf(documentId))
                .success(true)
                .createdAt(Instant.now())
                .build());
    }

    private String extractExtension(String originalName) {
        if (originalName == null) return "";
        int dot = originalName.lastIndexOf('.');
        if (dot < 0 || dot == originalName.length() - 1) return "";
        return "." + originalName.substring(dot + 1).toLowerCase();
    }
}
