package com.menko.building.presentation.rest.dto.request;

import jakarta.validation.constraints.NotBlank;

public record LogoutRequest(
        @NotBlank(message = "Le refresh token est requis")
        String refreshToken
) {}
