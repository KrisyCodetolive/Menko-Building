package com.menko.building.presentation.rest.dto.response;

public record TokenRefreshResponse(
        String accessToken,
        String refreshToken,
        long   expiresInSeconds
) {}
