package com.menko.building.presentation.rest.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record DQEVersionResponse(
        Long                   id,
        Long                   projectId,
        int                    versionNumber,
        BigDecimal             budgetTotal,
        String                 notes,
        boolean                isCurrent,
        Long                   createdByUserId,
        Instant                createdAt,
        List<LigneDQEResponse> lignes
) {}
