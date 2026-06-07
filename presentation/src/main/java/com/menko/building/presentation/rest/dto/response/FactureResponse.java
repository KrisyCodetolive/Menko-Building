package com.menko.building.presentation.rest.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record FactureResponse(
        Long       id,
        String     factureNumber,
        Long       devisId,
        Long       projectId,
        BigDecimal montantHt,
        BigDecimal tauxTva,
        BigDecimal montantTtc,
        String     statutPaiement,
        Long       createdByUserId,
        Instant    createdAt,
        Instant    updatedAt
) {}
