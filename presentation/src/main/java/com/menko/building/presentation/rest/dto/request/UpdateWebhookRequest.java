package com.menko.building.presentation.rest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record UpdateWebhookRequest(
        @Size(max = 255)
        String name,

        @Pattern(regexp = "https?://.+", message = "URL doit commencer par http:// ou https://")
        String url,

        List<@NotBlank String> events,

        @Size(min = 16, message = "Le secret doit contenir au moins 16 caractères")
        String secret,

        Boolean active
) {}
