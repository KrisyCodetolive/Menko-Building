package com.menko.building.presentation.rest.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record MateriauUtilisationResponse(
        Long       id,
        Long       materiauId,
        BigDecimal quantite,
        LocalDate  dateUtilisation,
        String     notes,
        Long       enregistrePar,
        Instant    createdAt
) {}
