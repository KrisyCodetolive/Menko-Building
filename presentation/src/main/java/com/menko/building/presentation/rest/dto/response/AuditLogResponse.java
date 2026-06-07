package com.menko.building.presentation.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record AuditLogResponse(
        Long    id,
        Long    userId,
        String  action,
        String  entityType,
        String  entityId,
        String  ipAddress,
        String  userAgent,
        boolean success,
        String  errorMessage,
        Instant createdAt
) {}
