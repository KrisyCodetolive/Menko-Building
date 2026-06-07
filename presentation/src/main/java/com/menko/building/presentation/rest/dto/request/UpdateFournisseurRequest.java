package com.menko.building.presentation.rest.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateFournisseurRequest(
        @NotBlank @Size(max = 200) String nom,
        @Size(max = 14) String siret,
        @Email @Size(max = 255) String email,
        @Size(max = 30) String telephone,
        String adresse,
        String notes,
        boolean active
) {}
