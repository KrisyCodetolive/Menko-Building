package com.menko.building.presentation.rest.dto.request;

import jakarta.validation.constraints.NotBlank;

public record UpdateDevisStatutRequest(
        @NotBlank String statut
) {}
