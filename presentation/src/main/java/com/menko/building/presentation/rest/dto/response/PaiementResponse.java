package com.menko.building.presentation.rest.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record PaiementResponse(
        Long       id,
        Long       factureId,
        BigDecimal montant,
        LocalDate  datePaiement,
        String     reference,
        Long       createdByUserId,
        Instant    createdAt
) {}
