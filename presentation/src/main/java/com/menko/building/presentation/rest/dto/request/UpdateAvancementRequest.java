package com.menko.building.presentation.rest.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateAvancementRequest(
        @NotNull @Min(0) @Max(100) Integer avancement
) {}
