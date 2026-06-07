package com.menko.building.presentation.rest.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record LigneDQEResponse(
        Long       id,
        Long       dqeVersionId,
        String     reference,
        String     description,
        BigDecimal quantiteEstimee,
        String     unite,
        BigDecimal prixUnitaire,
        BigDecimal coutTotal,
        int        ordre,
        Instant    createdAt,
        Instant    updatedAt
) {}
