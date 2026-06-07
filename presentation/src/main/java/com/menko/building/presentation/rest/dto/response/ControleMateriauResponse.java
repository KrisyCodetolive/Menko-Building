package com.menko.building.presentation.rest.dto.response;

import java.time.Instant;
import java.time.LocalDate;

public record ControleMateriauResponse(
        Long      id,
        Long      projectId,
        Long      materiauId,
        Long      controleurId,
        String    typeMateriau,
        LocalDate dateControle,
        String    observations,
        String    statut,
        Instant   createdAt,
        Instant   updatedAt
) {}
