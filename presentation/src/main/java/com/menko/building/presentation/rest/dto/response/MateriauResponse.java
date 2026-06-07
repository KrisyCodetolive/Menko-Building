package com.menko.building.presentation.rest.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record MateriauResponse(
        Long       id,
        Long       projectId,
        String     reference,
        String     description,
        BigDecimal quantiteDeclaree,
        BigDecimal quantiteRestante,
        String     unite,
        BigDecimal seuilAlerte,
        boolean    alerteSeuilBas,
        Instant    createdAt,
        Instant    updatedAt
) {}
