package com.menko.building.presentation.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record DocumentResponse(
        Long    id,
        Long    projectId,
        String  originalName,
        String  documentType,
        String  mimeType,
        Long    fileSize,
        int     version,
        Long    parentDocumentId,
        String  status,
        Long    uploadedByUserId,
        Instant createdAt
) {}
