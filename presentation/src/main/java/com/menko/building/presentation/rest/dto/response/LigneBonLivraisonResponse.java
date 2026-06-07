package com.menko.building.presentation.rest.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record LigneBonLivraisonResponse(
        Long       id,
        Long       bonLivraisonId,
        Long       materiauId,
        String     referenceMateriau,
        String     description,
        BigDecimal quantite,
        String     unite,
        BigDecimal quantiteRecue,
        Instant    createdAt
) {}
