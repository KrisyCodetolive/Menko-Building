package com.menko.building.presentation.rest.dto.response;

import java.time.Instant;

public record DocumentDownloadTokenResponse(
        Long    documentId,
        String  token,
        Instant expiresAt
) {}
