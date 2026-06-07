package com.menko.building.presentation.rest.dto.request;

import com.menko.building.domain.valueobject.PhaseType;

import java.time.LocalDate;

public record UpdatePhaseRequest(
        String    nom,
        PhaseType type,
        LocalDate dateDebut,
        LocalDate dateFinPrevue,
        LocalDate dateFinReelle,
        Long      responsableId,
        String    description,
        int       ordre
) {}
