package com.menko.building.presentation.rest.dto.response;

import java.time.Instant;

public record NotificationResponse(
        Long    id,
        Long    userId,
        String  type,
        String  titre,
        String  message,
        Long    projectId,
        boolean lue,
        Instant createdAt
) {}
