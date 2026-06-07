package com.menko.building.presentation.rest.dto.response;

import java.time.Instant;
import java.time.LocalDate;

public record BonLivraisonResponse(
        Long      id,
        Long      projectId,
        Long      fournisseurId,
        String    numero,
        LocalDate dateLivraisonPrevue,
        LocalDate dateLivraisonReelle,
        String    statut,
        String    notes,
        Long      createdBy,
        Instant   createdAt,
        Instant   updatedAt
) {}
