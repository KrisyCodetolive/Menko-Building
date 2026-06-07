package com.menko.building.presentation.rest.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record DevisResponse(
        Long       id,
        String     devisNumber,
        Long       projectId,
        String     clientName,
        String     description,
        BigDecimal montantHt,
        BigDecimal tauxTva,
        BigDecimal montantTtc,
        String     statut,
        Long       createdByUserId,
        Instant    createdAt,
        Instant    updatedAt
) {}
