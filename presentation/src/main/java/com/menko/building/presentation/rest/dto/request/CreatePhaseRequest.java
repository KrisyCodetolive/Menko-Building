package com.menko.building.presentation.rest.dto.request;

import com.menko.building.domain.valueobject.PhaseType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreatePhaseRequest(
        @NotBlank String nom,
        @NotNull PhaseType type,
        @NotNull LocalDate dateDebut,
        @NotNull LocalDate dateFinPrevue,
        Long      responsableId,
        String    description,
        @Min(0) int ordre
) {}
