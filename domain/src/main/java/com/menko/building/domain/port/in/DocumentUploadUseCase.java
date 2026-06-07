package com.menko.building.domain.port.in;

import com.menko.building.domain.model.Document;

import java.io.InputStream;

public interface DocumentUploadUseCase {

    record UploadCommand(
            Long        projectId,
            String      originalName,
            String      contentType,
            long        fileSize,
            InputStream content,
            String      documentType,
            Long        uploadedByUserId,
            Long        parentDocumentId   // null = nouveau document, non-null = nouvelle version
    ) {}

    Document uploadDocument(UploadCommand command);

    void deleteDocument(Long documentId, Long requestingUserId);
}
