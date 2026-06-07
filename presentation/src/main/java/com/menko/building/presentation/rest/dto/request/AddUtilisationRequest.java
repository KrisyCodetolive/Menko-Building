package com.menko.building.presentation.rest.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AddUtilisationRequest(
        @NotNull @DecimalMin(value = "0.001", inclusive = true) BigDecimal quantite,
        @NotNull LocalDate dateUtilisation,
        String notes
) {}
