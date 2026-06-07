package com.menko.building.presentation.rest.dto.request;

import jakarta.validation.constraints.NotBlank;

public record UpdateUserRequest(
        @NotBlank(message = "Le prénom est requis")
        String firstName,

        @NotBlank(message = "Le nom est requis")
        String lastName,

        @NotBlank(message = "Le rôle est requis")
        String roleName,

        Boolean active
) {}
