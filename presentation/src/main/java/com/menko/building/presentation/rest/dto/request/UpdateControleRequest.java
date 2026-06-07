package com.menko.building.presentation.rest.dto.request;

import com.menko.building.domain.valueobject.ControleStatut;

import java.time.LocalDate;

public record UpdateControleRequest(
        String         typeMateriau,
        LocalDate      dateControle,
        String         observations,
        ControleStatut statut
) {}
