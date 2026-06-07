package com.menko.building.presentation.rest.dto.response;

import java.time.Instant;
import java.time.LocalDate;

public record PlanningPhaseResponse(
        Long      id,
        Long      projectId,
        String    nom,
        String    type,
        LocalDate dateDebut,
        LocalDate dateFinPrevue,
        LocalDate dateFinReelle,
        Long      responsableId,
        int       avancement,
        String    description,
        int       ordre,
        boolean   enRetard,
        Instant   createdAt,
        Instant   updatedAt
) {}
