package com.menko.building.presentation.rest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateWebhookRequest(
        @NotBlank @Size(max = 255)
        String name,

        @NotBlank @Pattern(regexp = "https?://.+", message = "URL doit commencer par http:// ou https://")
        String url,

        @NotEmpty
        List<@NotBlank String> events,

        @NotBlank @Size(min = 16, message = "Le secret doit contenir au moins 16 caractères")
        String secret
) {}
