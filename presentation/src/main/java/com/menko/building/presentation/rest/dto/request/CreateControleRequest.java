package com.menko.building.presentation.rest.dto.request;

import com.menko.building.domain.valueobject.ControleStatut;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreateControleRequest(
        Long           materiauId,
        @NotNull Long  controleurId,
        @NotBlank String typeMateriau,
        @NotNull LocalDate dateControle,
        String         observations,
        ControleStatut statut
) {}
