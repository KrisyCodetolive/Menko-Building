package com.menko.building.presentation.rest.dto.request;

import jakarta.validation.constraints.NotNull;

public record AssignUserRequest(

        @NotNull(message = "L'identifiant utilisateur est requis")
        Long userId
) {}
