package com.menko.building.presentation.rest.dto.response;

public record LoginResponse(
        String      accessToken,
        String      refreshToken,
        long        expiresInSeconds,
        UserInfoDto user
) {
    public record UserInfoDto(
            Long   id,
            String email,
            String firstName,
            String lastName,
            String role
    ) {}
}
