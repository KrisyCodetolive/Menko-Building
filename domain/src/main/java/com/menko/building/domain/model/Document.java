package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.DocumentStatus;
import com.menko.building.domain.valueobject.DocumentType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder(toBuilder = true)
public class Document {

    private Long           id;
    private Long           projectId;
    private String         originalName;
    private String         storedName;
    private DocumentType   documentType;
    private String         mimeType;
    private Long           fileSize;
    private int            version;
    private Long           parentDocumentId;
    private DocumentStatus status;
    private Long           uploadedByUserId;
    private String         storagePath;
    private Instant        createdAt;
}
