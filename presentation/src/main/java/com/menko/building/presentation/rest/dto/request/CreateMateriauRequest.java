package com.menko.building.presentation.rest.dto.request;

import com.menko.building.domain.valueobject.Unite;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateMateriauRequest(
        @NotBlank String reference,
        @NotBlank String description,
        @NotNull @DecimalMin("0.0") BigDecimal quantiteDeclaree,
        @NotNull Unite unite,
        @DecimalMin("0.0") BigDecimal seuilAlerte
) {}
