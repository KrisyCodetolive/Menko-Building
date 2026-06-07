package com.menko.building.infrastructure.persistence.adapter;

import com.menko.building.domain.model.Document;
import com.menko.building.domain.port.out.DocumentRepositoryPort;
import com.menko.building.domain.valueobject.DocumentStatus;
import com.menko.building.domain.valueobject.DocumentType;
import com.menko.building.infrastructure.persistence.entity.DocumentEntity;
import com.menko.building.infrastructure.persistence.repository.DocumentJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class DocumentRepositoryAdapter implements DocumentRepositoryPort {

    private final DocumentJpaRepository documentJpaRepository;

    @Override
    @Transactional(readOnly = true)
    public Optional<Document> findById(Long id) {
        return documentJpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Document> findByProjectId(Long projectId) {
        return documentJpaRepository.findByProjectIdOrderByCreatedAtDesc(projectId)
                .stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public Document save(Document document) {
        DocumentEntity entity;

        if (document.getId() != null) {
            entity = documentJpaRepository.findById(document.getId())
                    .orElseThrow(() -> new IllegalStateException(
                            "Document introuvable pour sauvegarde : " + document.getId()));
        } else {
            entity = new DocumentEntity();
            entity.setCreatedAt(document.getCreatedAt() != null ? document.getCreatedAt() : Instant.now());
        }

        entity.setProjectId(document.getProjectId());
        entity.setOriginalName(document.getOriginalName());
        entity.setStoredName(document.getStoredName());
        entity.setDocumentType(document.getDocumentType() != null ? document.getDocumentType().name() : null);
        entity.setMimeType(document.getMimeType());
        entity.setFileSize(document.getFileSize());
        entity.setVersion(document.getVersion());
        entity.setParentDocumentId(document.getParentDocumentId());
        entity.setStatus(document.getStatus() != null ? document.getStatus().name() : DocumentStatus.ACTIF.name());
        entity.setUploadedByUserId(document.getUploadedByUserId());
        entity.setStoragePath(document.getStoragePath());

        return toDomain(documentJpaRepository.save(entity));
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        documentJpaRepository.deleteById(id);
    }

    // ===== Mapping =====

    private Document toDomain(DocumentEntity e) {
        return Document.builder()
                .id(e.getId())
                .projectId(e.getProjectId())
                .originalName(e.getOriginalName())
                .storedName(e.getStoredName())
                .documentType(e.getDocumentType() != null ? DocumentType.fromString(e.getDocumentType()) : null)
                .mimeType(e.getMimeType())
                .fileSize(e.getFileSize())
                .version(e.getVersion())
                .parentDocumentId(e.getParentDocumentId())
                .status(e.getStatus() != null ? DocumentStatus.fromString(e.getStatus()) : null)
                .uploadedByUserId(e.getUploadedByUserId())
                .storagePath(e.getStoragePath())
                .createdAt(e.getCreatedAt())
                .build();
    }
}
