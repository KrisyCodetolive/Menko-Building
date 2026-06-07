package com.menko.building.presentation.rest.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateDQERequest(
        @NotNull              Long   projectId,
        @Size(max = 1000)     String notes
) {}
